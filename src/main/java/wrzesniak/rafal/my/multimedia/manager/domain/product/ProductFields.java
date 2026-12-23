package wrzesniak.rafal.my.multimedia.manager.domain.product;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsLast;
import static java.util.Comparator.reverseOrder;

/**
 * Fields a client may filter and sort products by. Names are part of the API: the frontend sends them.
 */
public class ProductFields<T> {

    private final Map<String, Function<T, ?>> filterable = new HashMap<>();
    private final Map<String, Comparator<T>> ascending = new HashMap<>();
    private final Map<String, Comparator<T>> descending = new HashMap<>();

    /** Field to filter and sort by. */
    public <V extends Comparable<? super V>> ProductFields<T> sortable(String name, Function<T, V> getter) {
        // Products without a value go last in both directions.
        ascending.put(name, Comparator.comparing(getter, nullsLast(naturalOrder())));
        descending.put(name, Comparator.comparing(getter, nullsLast(reverseOrder())));
        return filterable(name, getter);
    }

    /** Field to filter by only. */
    public ProductFields<T> filterable(String name, Function<T, ?> getter) {
        filterable.put(name, getter);
        return this;
    }

    public boolean contains(T product, String name, String text) {
        Function<T, ?> getter = filterable.get(name);
        Object value = getter == null ? null : getter.apply(product);
        return value != null && value.toString().toLowerCase().contains(text.toLowerCase());
    }

    /** Keeps the current order for a field that cannot be sorted by. */
    public Comparator<T> comparator(String name, boolean isAscending) {
        return (isAscending ? ascending : descending).getOrDefault(name, (_, _) -> 0);
    }
}
