import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Модульные тесты для проверки файловых операций и форматирования размеров. */
class FileServiceTest {

    /** Временная папка, очищаемая JUnit после каждого теста. */
    @TempDir
    Path tempDir;

    /** Экземпляр тестируемого сервиса. */
    private final FileService service = new FileService();

    /** Проверяет чтение папки и расчёт занимаемого объёма каждого файла. */
    @Test
    void listsDirectoryAndCalculatesSizes() throws IOException {
        Files.createDirectory(tempDir.resolve("docs"));
        Files.writeString(tempDir.resolve("alpha.txt"), "12345");
        Files.write(tempDir.resolve("beta.bin"), new byte[2048]);

        List<FileItem> items = service.listDirectory(tempDir, "");

        assertEquals(3, items.size());
        assertTrue(items.get(0).isDirectory());
        assertEquals("docs", items.get(0).getName());
        assertEquals(5L, items.get(1).getSizeBytes());
        assertEquals("5 Б", items.get(1).getFormattedSize());
        assertEquals(2048L, items.get(2).getSizeBytes());
        assertEquals("2.00 КиБ", items.get(2).getFormattedSize());
        assertEquals(2053L, service.calculateTotalFilesSize(items));
    }

    /** Проверяет фильтрацию элементов папки по имени. */
    @Test
    void filtersDirectoryItemsByName() throws IOException {
        Files.writeString(tempDir.resolve("report_final.docx"), "data");
        Files.writeString(tempDir.resolve("notes.txt"), "data");

        List<FileItem> filtered = service.listDirectory(tempDir, "REPORT");

        assertEquals(1, filtered.size());
        assertEquals("report_final.docx", filtered.get(0).getName());
    }

    /** Проверяет копирование файла в другую папку и запрет случайной перезаписи. */
    @Test
    void copiesFileAndProtectsAgainstOverwrite() throws IOException {
        Path source = Files.writeString(tempDir.resolve("source.txt"), "Hello Java");
        Path targetDir = Files.createDirectory(tempDir.resolve("backup"));

        Path copied = service.copyFile(source, targetDir, false);

        assertTrue(Files.exists(copied));
        assertEquals("Hello Java", Files.readString(copied));
        assertThrows(IOException.class, () -> service.copyFile(source, targetDir, false));
    }

    /** Проверяет выброс исключений при неверных путях и попытке копирования папки. */
    @Test
    void rejectsInvalidPathsAndDirectoryCopy() throws IOException {
        Path subDir = Files.createDirectory(tempDir.resolve("folder"));
        Path nonExistent = tempDir.resolve("missing_folder");

        assertThrows(IOException.class, () -> service.listDirectory(nonExistent, ""));
        assertThrows(IOException.class, () -> service.copyFile(subDir, tempDir, false));
    }
}
