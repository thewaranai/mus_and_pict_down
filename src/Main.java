import java.io.*;
import java.net.URL;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.file.*;
import java.util.concurrent.*;

public class Main {

    private static final String picUrls = "urls_pict.txt";
    private static final String musUrls = "urls_music.txt";

    private static final String picPath = "pictures/";
    private static final String musPath = "music/";
    private static final int THREAD_POOL_SIZE = 10;

    public static void main(String[] args) {

        try {
            Files.createDirectories(Paths.get(picPath));
            Files.createDirectories(Paths.get(musPath));

            System.out.println("\nЗагрузка музыки...");
            downloadFromList(musUrls, musPath, "song", ".mp3");

            System.out.println("\nЗагрузка картинок...");
            downloadFromList(picUrls, picPath, "picture", ".jpg");

            System.out.println("\nВсе загрузки завершены.");
        } catch (IOException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void downloadFromList(String listFile,
                                         String saveDir,
                                         String prefix,
                                         String extension) {

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        try (BufferedReader reader = new BufferedReader(new FileReader(listFile))) {
            String url;
            int count = 0;
            var futures = new java.util.ArrayList<Future<?>>();

            while ((url = reader.readLine()) != null) {
                if (url.trim().isEmpty()) continue;

                final String currentUrl = url;
                final String savePath = saveDir + prefix + (count + 1) + extension;
                final int currentCount = count + 1;

                Future<?> future = executor.submit(() -> {
                    System.out.println("Скачивание: " + currentUrl);
                    try {
                        saveFromUrl(currentUrl, savePath);
                        System.out.println("Сохранено: " + savePath);
                    } catch (IOException e) {
                        System.out.println("Ошибка при скачивании " + currentUrl + ": " + e.getMessage());
                    }
                });

                futures.add(future);
                count++;
            }

            for (Future<?> f : futures) {
                try {
                    f.get();
                } catch (ExecutionException e) {
                    System.out.println("Ошибка выполнения задачи: " + e.getCause().getMessage());
                } catch (InterruptedException e) {
                    System.out.println("Задача была прервана: " + e.getMessage());
                    Thread.currentThread().interrupt();
                }
            }

            System.out.println("Обработано ссылок: " + count);

        } catch (IOException e) {
            System.out.println("Ошибка чтения списка: " + e.getMessage());
        } finally {
            // Корректно завершаем пул потоков
            executor.shutdown();
            try {
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private static void saveFromUrl(String strUrl, String strfile) throws IOException {
        URL url = new URL(strUrl);
        var connection = (java.net.HttpURLConnection) url.openConnection();

        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");

        try (ReadableByteChannel channel = Channels.newChannel(connection.getInputStream());
             FileOutputStream fos = new FileOutputStream(strfile)) {
            fos.getChannel().transferFrom(channel, 0, Long.MAX_VALUE);
        }
    }
}