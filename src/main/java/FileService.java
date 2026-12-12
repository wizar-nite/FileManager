import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Сервис для чтения содержимого папок, подсчёта объёма и копирования файлов. */
public class FileService {

    /** Возвращает отсортированный список файлов и папок с использованием Stream API.
     * @param directory путь к папке
     * @param filterQuery фильтр по имени (может быть пустым или null)
     * @return список элементов директории
     * @throws IOException если папка не существует или недоступна */
    public List<FileItem> listDirectory(Path directory, String filterQuery) throws IOException {
        if (directory == null || !Files.exists(directory)) {
            throw new IOException("Указанная директория не существует.");
        }
        if (!Files.isDirectory(directory)) {
            throw new IOException("Указанный путь не является директорией.");
        }

        String filter = filterQuery == null ? "" : filterQuery.trim().toLowerCase();

        try (Stream<Path> stream = Files.list(directory)) {
            return stream
                    .map(this::toFileItem)
                    .filter(item -> filter.isEmpty() || item.getName().toLowerCase().contains(filter))
                    .sorted(Comparator.comparing(FileItem::isDirectory).reversed()
                            .thenComparing(item -> item.getName().toLowerCase()))
                    .collect(Collectors.toList());
        }
    }

    /** Преобразует путь в модель FileItem и определяет размер файла.
     * @param path путь к элементу
     * @return объект FileItem */
    private FileItem toFileItem(Path path) {
        String name = path.getFileName() != null ? path.getFileName().toString() : path.toString();
        boolean isDir = Files.isDirectory(path);
        long size = -1L;
        if (!isDir) {
            try {
                size = Files.size(path);
            } catch (IOException ignored) {
                size = 0L;
            }
        }
        return new FileItem(path, name, isDir, size);
    }

    /** Подсчитывает суммарный объём всех файлов в списке через Stream API.
     * @param items список элементов папки
     * @return общий объём в байтах */
    public long calculateTotalFilesSize(List<FileItem> items) {
        if (items == null) {
            return 0L;
        }
        return items.stream()
                .filter(item -> !item.isDirectory() && item.getSizeBytes() > 0)
                .mapToLong(FileItem::getSizeBytes)
                .sum();
    }

    /** Копирует выбранный файл в целевую директорию.
     * @param sourceFile исходный файл
     * @param targetDirectory целевая папка
     * @param overwrite разрешить перезапись существующего файла
     * @return путь к скопированному файлу
     * @throws IOException при ошибке доступа или конфликте имён */
    public Path copyFile(Path sourceFile, Path targetDirectory, boolean overwrite) throws IOException {
        validateCopyArguments(sourceFile, targetDirectory);

        Path targetFile = targetDirectory.resolve(sourceFile.getFileName());
        if (sourceFile.toAbsolutePath().normalize().equals(targetFile.toAbsolutePath().normalize())) {
            throw new IOException("Нельзя скопировать файл в ту же самую директорию.");
        }
        if (Files.exists(targetFile) && !overwrite) {
            throw new IOException("Файл с именем «" + sourceFile.getFileName() + "» уже существует в целевой папке.");
        }

        if (overwrite) {
            return Files.copy(sourceFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }
        return Files.copy(sourceFile, targetFile);
    }

    /** Проверяет корректность исходного файла и целевой директории.
     * @param sourceFile исходный файл
     * @param targetDirectory целевая папка
     * @throws IOException если параметры некорректны */
    private void validateCopyArguments(Path sourceFile, Path targetDirectory) throws IOException {
        if (sourceFile == null || !Files.exists(sourceFile)) {
            throw new IOException("Исходный файл не найден.");
        }
        if (Files.isDirectory(sourceFile)) {
            throw new IOException("Выбрана папка. Копирование поддерживается только для файлов.");
        }
        if (targetDirectory == null || !Files.exists(targetDirectory)) {
            throw new IOException("Целевая директория не существует.");
        }
        if (!Files.isDirectory(targetDirectory)) {
            throw new IOException("Указанный путь назначения не является директорией.");
        }
    }
}
