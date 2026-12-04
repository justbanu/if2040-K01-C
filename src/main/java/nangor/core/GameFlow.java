package nangor.core;

/** Transisi yang dapat diminta oleh sebuah GameState. */
interface GameFlow {
    void startSession();
    void showHelp();
    void returnToMenu();
    void pause();
    void resume();
    void exit();
    void reject();
}
