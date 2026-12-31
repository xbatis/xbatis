package cn.xbatis.core.db.reflect;

import java.util.Objects;

public final class Ref<V> {

    private V value;

    public Ref(V value) {
        this.value = value;
    }

    public static <V> Ref<V> empty() {
        //创建临时
        return new Ref(null);
    }

    public V get() {
        return value;
    }

    void set(V value) {
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Ref<?> ref = (Ref<?>) o;
        return Objects.equals(value, ref.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public String toString() {
        return "Ref{" +
                "value=" + value +
                '}';
    }
}
