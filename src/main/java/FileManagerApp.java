import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Главное окно файлового менеджера на базе JavaFX. */
public final class FileManagerApp extends Application {

    /** Логгер приложения. */
    private static final Logger LOG = LogManager.getLogger(FileManagerApp.class);

    /** Сервис файловых операций. */
    private final FileService fileService = new FileService();
    /** Список элементов для отображения в таблице. */
    private final ObservableList<FileItem> tableItems = FXCollections.observableArrayList();

    /** Адресная строка текущего пути. */
    private final TextField pathField = new TextField();
    /** Поле фильтрации элементов по имени. */
    private final TextField filterField = new TextField();
    /** Таблица содержимого папки. */
    private final TableView<FileItem> fileTable = new TableView<>(tableItems);
    /** Строка состояния со сводкой по папке. */
    private final Label statusLabel = new Label("Готово к работе");
    /** Область журнала событий в окне. */
    private final TextArea logArea = new TextArea();

    /** Текущая открытая директория. */
    private Path currentDirectory;
    /** Основное окно приложения. */
    private Stage primaryStage;

    /** Создаёт и отображает окно файлового менеджера.
     * @param stage главная сцена JavaFX */
    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        configureTable();
        configureLogArea();

        VBox root = new VBox(10,
                createNavigationBar(),
                createFilterBar(),
                fileTable,
                createActionBar(),
                statusLabel,
                logArea
        );
        root.setPadding(new Insets(12));
        VBox.setVgrow(fileTable, Priority.ALWAYS);

        stage.setTitle("Файловый менеджер");
        stage.setScene(new Scene(root, 860, 620));
        stage.setMinWidth(700);
        stage.setMinHeight(500);
        stage.show();

        Path startPath = Paths.get(System.getProperty("user.home"));
        openDirectory(startPath);
        logInfo("Приложение запущено. Открыта директория: " + startPath);
    }

    /** Собирает верхнюю панель навигации.
     * @return панель с кнопками перехода и адресной строкой */
    private HBox createNavigationBar() {
        Button upButton = new Button("↑ Вверх");
        upButton.setOnAction(e -> navigateUp());

        pathField.setPromptText("Введите путь к директории...");
        HBox.setHgrow(pathField, Priority.ALWAYS);
        pathField.setOnAction(e -> openFromTextField());

        Button goButton = new Button("Перейти");
        goButton.setOnAction(e -> openFromTextField());

        Button browseButton = new Button("Обзор...");
        browseButton.setOnAction(e -> chooseDirectoryDialog());

        return new HBox(8, upButton, new Label("Путь:"), pathField, goButton, browseButton);
    }

    /** Собирает панель фильтрации по имени.
     * @return панель поиска */
    private HBox createFilterBar() {
        filterField.setPromptText("Фильтр по имени файла или папки...");
        HBox.setHgrow(filterField, Priority.ALWAYS);
        filterField.textProperty().addListener((obs, oldVal, newVal) -> refreshCurrentDirectory());

        Button clearFilterButton = new Button("Сбросить");
        clearFilterButton.setOnAction(e -> filterField.clear());

        return new HBox(8, new Label("Поиск:"), filterField, clearFilterButton);
    }

    /** Собирает нижнюю панель действий над файлами.
     * @return панель кнопок действий */
    private HBox createActionBar() {
        Button copyButton = new Button("Копировать выбранный файл в...");
        copyButton.setOnAction(e -> handleCopySelectedFile());

        Button refreshButton = new Button("Обновить");
        refreshButton.setOnAction(e -> refreshCurrentDirectory());

        return new HBox(8, copyButton, refreshButton);
    }

    /** Настраивает колонки таблицы и открытие папок по двойному клику. */
    private void configureTable() {
        TableColumn<FileItem, String> nameCol = new TableColumn<>("Имя");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        nameCol.setPrefWidth(460);

        TableColumn<FileItem, String> typeCol = new TableColumn<>("Тип");
        typeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTypeLabel()));
        typeCol.setPrefWidth(120);

        TableColumn<FileItem, String> sizeCol = new TableColumn<>("Занимаемый объём");
        sizeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFormattedSize()));
        sizeCol.setPrefWidth(220);

        fileTable.getColumns().addAll(nameCol, typeCol, sizeCol);
        fileTable.setPlaceholder(new Label("Директория пуста или элементы не найдены"));

        fileTable.setRowFactory(tv -> {
            TableRow<FileItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    FileItem item = row.getItem();
                    if (item.isDirectory()) {
                        openDirectory(item.getPath());
                    }
                }
            });
            return row;
        });
    }

    /** Настраивает область журнала событий. */
    private void configureLogArea() {
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setPrefHeight(130);
    }

    /** Открывает директорию по введённому в поле пути. */
    private void openFromTextField() {
        String rawPath = pathField.getText().trim();
        if (rawPath.isEmpty()) {
            showError("Путь не задан", "Введите путь к директории.");
            return;
        }
        try {
            openDirectory(Paths.get(rawPath));
        } catch (Exception ex) {
            showError("Некорректный путь", "Не удалось распознать путь: " + ex.getMessage());
        }
    }

    /** Открывает диалог выбора директории для перехода. */
    private void chooseDirectoryDialog() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Выберите директорию");
        if (currentDirectory != null && currentDirectory.toFile().exists()) {
            chooser.setInitialDirectory(currentDirectory.toFile());
        }
        File selected = chooser.showDialog(primaryStage);
        if (selected != null) {
            openDirectory(selected.toPath());
        }
    }

    /** Переходит в родительскую директорию. */
    private void navigateUp() {
        if (currentDirectory != null && currentDirectory.getParent() != null) {
            openDirectory(currentDirectory.getParent());
        } else {
            logInfo("Достигнут корневой каталог.");
        }
    }
    /** Загружает содержимое папки и обновляет таблицу.
     * @param directory путь к папке */
    private void openDirectory(Path directory) {
        try {
            List<FileItem> items = fileService.listDirectory(directory, filterField.getText());
            currentDirectory = directory.toAbsolutePath().normalize();
            pathField.setText(currentDirectory.toString());
            tableItems.setAll(items);

            long filesCount = items.stream().filter(i -> !i.isDirectory()).count();
            long totalSize = fileService.calculateTotalFilesSize(items);
            statusLabel.setText(String.format("Элементов: %d (файлов: %d) | Суммарный объём файлов: %s",
                    items.size(), filesCount, SizeFormatter.format(totalSize)));
        } catch (IOException ex) {
            showError("Ошибка чтения директории", ex.getMessage());
        }
    }

    /** Обновляет список элементов текущей папки. */
    private void refreshCurrentDirectory() {
        if (currentDirectory != null) {
            openDirectory(currentDirectory);
        }
    }

    /** Запускает копирование выбранного файла в другую директорию. */
    private void handleCopySelectedFile() {
        FileItem selected = fileTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Файл не выбран", "Выберите файл в таблице перед копированием.");
            return;
        }
        if (selected.isDirectory()) {
            showError("Выбрана директория", "Копирование поддерживается только для файлов. Выберите файл.");
            return;
        }

        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Выберите целевую директорию для копирования");
        if (currentDirectory != null && currentDirectory.toFile().exists()) {
            chooser.setInitialDirectory(currentDirectory.toFile());
        }
        File targetDir = chooser.showDialog(primaryStage);
        if (targetDir == null) {
            return;
        }

        performCopyWithConfirmation(selected.getPath(), targetDir.toPath());
    }

    /** Копирует файл с запросом подтверждения при совпадении имён.
     * @param sourceFile исходный файл
     * @param targetDir целевая папка */
    private void performCopyWithConfirmation(Path sourceFile, Path targetDir) {
        try {
            Path copied = fileService.copyFile(sourceFile, targetDir, false);
            logInfo("Файл скопирован: " + sourceFile + " -> " + copied);
        } catch (IOException ex) {
            if (ex.getMessage() != null && ex.getMessage().contains("уже существует")) {
                if (confirmOverwrite(sourceFile.getFileName().toString())) {
                    try {
                        Path copied = fileService.copyFile(sourceFile, targetDir, true);
                        logInfo("Файл перезаписан: " + sourceFile + " -> " + copied);
                    } catch (IOException retryEx) {
                        showError("Ошибка копирования", retryEx.getMessage());
                    }
                }
            } else {
                showError("Ошибка копирования", ex.getMessage());
            }
        }
    }

    /** Запрашивает подтверждение перезаписи существующего файла.
     * @param fileName имя файла
     * @return true, если пользователь подтвердил замену */
    private boolean confirmOverwrite(String fileName) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(primaryStage);
        confirm.setTitle("Подтверждение перезаписи");
        confirm.setHeaderText("Файл «" + fileName + "» уже существует в целевой директории.");
        confirm.setContentText("Заменить существующий файл?");
        Optional<ButtonType> result = confirm.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    /** Пишет информационное сообщение в Log4j и в журнал окна.
     * @param message текст сообщения */
    private void logInfo(String message) {
        LOG.info(message);
        logArea.appendText(message + "\n");
    }

    /** Показывает окно ошибки и записывает предупреждение в лог.
     * @param title заголовок окна
     * @param message текст ошибки */
    private void showError(String title, String message) {
        LOG.warn("{}: {}", title, message);
        logArea.appendText("[Ошибка] " + title + ": " + message + "\n");
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(primaryStage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /** Точка входа JavaFX-приложения.
     * @param args аргументы командной строки */
    public static void main(String[] args) {
        launch(args);
    }
}
