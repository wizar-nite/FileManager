import java.nio.file.Path;

/** Элемент файловой системы (файл или папка) для отображения в таблице. */
public final class FileItem {

    /** Полный путь к элементу. */
    private final Path path;
    /** Имя файла или папки. */
    private final String name;
    /** Признак директории. */
    private final boolean directory;
    /** Размер файла в байтах (-1 для папок). */
    private final long sizeBytes;

    /** Создаёт элемент файловой системы.
     * @param path полный путь
     * @param name отображаемое имя
     * @param directory true, если это папка
     * @param sizeBytes размер в байтах */
    public FileItem(Path path, String name, boolean directory, long sizeBytes) {
        this.path = path;
        this.name = name;
        this.directory = directory;
        this.sizeBytes = sizeBytes;
    }

    /** Возвращает путь к элементу.
     * @return путь */
    public Path getPath() {
        return path;
    }

    /** Возвращает имя файла или папки.
     * @return имя */
    public String getName() {
        return name;
    }

    /** Проверяет, является ли элемент папкой.
     * @return true для папки, false для файла */
    public boolean isDirectory() {
        return directory;
    }

    /** Возвращает строковый тип элемента.
     * @return "Папка" или "Файл" */
    public String getTypeLabel() {
        return directory ? "Папка" : "Файл";
    }

    /** Возвращает размер файла в байтах.
     * @return размер в байтах */
    public long getSizeBytes() {
        return sizeBytes;
    }

    /** Возвращает отформатированный объём файла для таблицы.
     * @return строка с объёмом файла или прочерк для папки */
    public String getFormattedSize() {
        return directory ? "—" : SizeFormatter.format(sizeBytes);
    }
}
