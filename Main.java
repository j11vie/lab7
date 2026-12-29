import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.player.Player;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class Main {

    public static void main(String[] args) {
        String[] picture;
        String[] music;

        // читаем файл со ссылками: в каждой строке "ссылка путь"
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream("src/links.txt"), "UTF-8"))) {
            String first = reader.readLine();
            String second = reader.readLine();
            if (first == null || second == null) {
                System.out.println("В файле links.txt должно быть 2 строки: сначала картинка, потом mp3");
                return;
            }
            picture = first.trim().split("\\s+", 2);
            music = second.trim().split("\\s+", 2);
        } catch (IOException e) {
            System.out.println("Не получилось открыть src/links.txt: " + e.getMessage());
            return;
        }

        if (picture.length < 2 || music.length < 2) {
            System.out.println("Неправильный формат. Нужно так: <ссылка> <путь>");
            return;
        }

        Loader picLoader = new Loader(picture[0], picture[1], "Картинка");
        Loader mp3Loader = new Loader(music[0], music[1], "Музыка");

        // качаем оба файла одновременно
        picLoader.start();
        mp3Loader.start();
        try {
            picLoader.join();
            mp3Loader.join();
        } catch (InterruptedException e) {
            System.out.println("Скачивание прервано");
            return;
        }

        if (mp3Loader.done) {
            play(music[1]);
        } else {
            System.out.println("Музыка не скачалась, включать нечего");
        }
    }

    static void play(String path) {
        System.out.println("Играет: " + path);
        try (BufferedInputStream in = new BufferedInputStream(new FileInputStream(path))) {
            Player player = new Player(in);
            player.play();
            player.close();
            System.out.println("Песня закончилась");
        } catch (IOException e) {
            System.out.println("Не удалось открыть файл: " + e.getMessage());
        } catch (JavaLayerException e) {
            System.out.println("Не удалось проиграть mp3: " + e.getMessage());
        }
    }
}

class Loader extends Thread {
    String link;
    String path;
    String title;
    boolean done = false;

    Loader(String link, String path, String title) {
        this.link = link;
        this.path = path.trim();
        this.title = title;
    }

    @Override
    public void run() {
        System.out.println(title + ": скачивание началось");
        long begin = System.currentTimeMillis();
        try {
            File file = new File(path);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }

            HttpURLConnection con = (HttpURLConnection) new URL(link).openConnection();
            con.setConnectTimeout(10000);
            con.setReadTimeout(20000);
            con.setRequestProperty("User-Agent", "Mozilla/5.0");

            try (InputStream in = con.getInputStream();
                 OutputStream out = new BufferedOutputStream(new FileOutputStream(file))) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
            }
            done = true;
            long time = System.currentTimeMillis() - begin;
            System.out.println(title + ": готово за " + time + " мс, сохранено в " + path);
        } catch (IOException e) {
            System.out.println(title + ": ошибка скачивания - " + e.getMessage());
        }
    }
}
