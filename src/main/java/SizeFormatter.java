import java.util.Locale;

/** Переводит размер файла из байтов в Б, КиБ, МиБ или ГиБ. */
public final class SizeFormatter {

    /** Запрет создания экземпляра служебного класса. */
    private SizeFormatter() {
    }

    /** Форматирует объём данных в байтах в строку с единицей измерения.
     * @param bytes размер в байтах
     * @return отформатированная строка размера */
    public static String format(long bytes) {
        if (bytes < 0) {
            return "—";
        }
        if (bytes < 1024) {
            return bytes + " Б";
        }
        double value = bytes;
        String[] units = {"Б", "КиБ", "МиБ", "ГиБ", "ТиБ"};
        int unitIndex = 0;
        while (value >= 1024 && unitIndex < units.length - 1) {
            value /= 1024.0;
            unitIndex++;
        }
        return String.format(Locale.US, "%.2f %s", value, units[unitIndex]);
    }
}
