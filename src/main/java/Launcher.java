/** Точка входа для запуска JavaFX-приложения из собранного JAR-архива. */
public final class Launcher {

    /** Запрет создания экземпляра служебного класса. */
    private Launcher() {
    }

    /** Передаёт управление методу запуска JavaFX.
     * @param args аргументы командной строки */
    public static void main(String[] args) {
        FileManagerApp.main(args);
    }
}
