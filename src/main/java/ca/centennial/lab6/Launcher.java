package ca.centennial.lab6;

/**
 * Small launcher class.
 *
 * <p>IntelliJ can run a class that directly extends {@link javafx.application.Application}
 * and sometimes reports "JavaFX runtime components are missing". Running this
 * class instead avoids that check, so the green Run button works with the Maven
 * classpath.</p>
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        LottoApp.main(args);
    }
}
