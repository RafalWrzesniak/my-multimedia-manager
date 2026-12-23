package wrzesniak.rafal.my.multimedia.manager.domain.book.objects;

import java.util.Comparator;

public record Series(String name,
                     int position) implements Comparable<Series> {

    private static final Comparator<Series> BY_NAME_AND_POSITION = Comparator.comparing(Series::name).thenComparingInt(Series::position);

    @Override
    public int compareTo(Series other) {
        return BY_NAME_AND_POSITION.compare(this, other);
    }

    @Override
    public String toString() {
        return "%s (tom %d)".formatted(name, position);
    }
}
