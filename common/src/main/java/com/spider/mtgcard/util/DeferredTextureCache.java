package com.spider.mtgcard.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Render-thread cache: removals retire resources; only a completed frame may drain them. */
public final class DeferredTextureCache<K,V> {
    private final LinkedHashMap<K,V> active = new LinkedHashMap<>(16,0.75f,true);
    private final List<V> retired = new ArrayList<>();

    public V get(K key) { return active.get(key); }
    public void put(K key,V value) {
        V previous=active.put(key,value);
        if(previous!=null && previous!=value)retired.add(previous);
    }
    public void clear() { retired.addAll(active.values()); active.clear(); }
    public List<V> finishFrame(int limit) {
        if(limit<0)throw new IllegalArgumentException("Negative texture limit");
        while(active.size()>limit) {
            var iterator=active.entrySet().iterator();
            var entry=iterator.next();
            retired.add(entry.getValue());
            iterator.remove();
        }
        List<V> result=List.copyOf(retired);
        retired.clear();
        return result;
    }
}
