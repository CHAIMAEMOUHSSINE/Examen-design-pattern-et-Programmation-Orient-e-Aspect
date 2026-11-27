package chaimae.net.aop;

import chaimae.net.cache.Versioned;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;

/** Cache par identite, methode et version ; aucune exception n'est memorisee. */
@Aspect
public class CacheAspect {
    private static final class Key extends WeakReference<Object> {
        private final int hash;
        Key(Object value, ReferenceQueue<Object> queue) {
            super(value, queue);
            hash = System.identityHashCode(value);
        }
        @Override public int hashCode() { return hash; }
        @Override public boolean equals(Object other) {
            return this == other || other instanceof Key key && get() != null && get() == key.get();
        }
    }

    private record Entry(long version, Object result) { }
    public record Statistics(long hits, long misses, int entries) { }
    private final ReferenceQueue<Object> collected = new ReferenceQueue<>();
    private final Map<Key, Map<String, Entry>> cache = new HashMap<>();
    private long hits;
    private long misses;

    @Around("execution(@chaimae.net.annotation.Cachable * *(..))")
    public Object cached(ProceedingJoinPoint point) throws Throwable {
        Object target = point.getTarget();
        if (!(target instanceof Versioned versioned) || point.getArgs().length != 0) {
            throw new IllegalArgumentException("@Cachable exige un objet Versioned et une methode sans argument.");
        }
        synchronized (target) {
            long version = versioned.version();
            String method = point.getSignature().toLongString();
            Key lookup = new Key(target, null);
            synchronized (cache) {
                purge();
                Map<String, Entry> methods = cache.get(lookup);
                Entry entry = methods == null ? null : methods.get(method);
                if (entry != null && entry.version() == version) {
                    hits++;
                    return entry.result();
                }
                misses++;
            }
            Object result = point.proceed();
            synchronized (cache) {
                Map<String, Entry> methods = cache.get(lookup);
                if (methods == null) {
                    methods = new HashMap<>();
                    cache.put(new Key(target, collected), methods);
                }
                methods.put(method, new Entry(version, result));
            }
            return result;
        }
    }

    private void purge() {
        Key key;
        while ((key = (Key) collected.poll()) != null) { cache.remove(key); }
    }

    public Statistics statistics() {
        synchronized (cache) {
            purge();
            return new Statistics(hits, misses, cache.values().stream().mapToInt(Map::size).sum());
        }
    }

    public void clear() {
        synchronized (cache) {
            cache.clear();
            purge();
            hits = 0;
            misses = 0;
        }
    }
}
