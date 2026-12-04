package nangor.core;

/** Sumber waktu yang dapat diganti pada tes. */
@FunctionalInterface
public interface NanoClock {
    long nanoTime();
}
