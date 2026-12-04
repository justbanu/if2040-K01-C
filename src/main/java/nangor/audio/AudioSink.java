package nangor.audio;

/** Tujuan keluaran suara; dipisah agar dapat diganti pada tes. */
public interface AudioSink extends AutoCloseable {
    void play(byte[] pcm) throws Exception;

    @Override
    default void close() { }
}
