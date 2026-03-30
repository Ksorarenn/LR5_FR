package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.nio.charset.Charset;

/**
 * Класс представляет TCP-соединение
 */
public class TCPConnection {
    private static final Logger log = LoggerFactory.getLogger(TCPConnection.class);
    private final Socket socket;
    private final Thread thread;
    private final TCPConnectionListener eventListener;
    private final BufferedReader in;
    private final BufferedWriter out;

    public TCPConnection(TCPConnectionListener eventListener, String ipAddress, int port) throws IOException {
        this(eventListener, new Socket(ipAddress, port));
    }

    public TCPConnection(TCPConnectionListener eventListener, Socket socket) throws IOException {
        this.eventListener = eventListener;
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), Charset.forName("UTF-8")));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), Charset.forName("UTF-8")));
        log.debug("Создано TCP-соединение: {}", socket.getRemoteSocketAddress());
        thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    eventListener.onConnectionReady(TCPConnection.this);
                    while (!thread.isInterrupted()) {
                        String line = in.readLine();
                        log.trace("Получены данные: {}", line);
                        eventListener.onReceiveString(TCPConnection.this, line);
                    }
                } catch (IOException e) {
                    log.debug("Поток чтения завершен: {}", e.getMessage());
                    eventListener.onException(TCPConnection.this, e);
                } finally {
                    eventListener.onDisconnect(TCPConnection.this);
                }
            }
        });
        thread.start();
    }

    public synchronized void sendString(String value) {
        try {
            log.trace("Отправка данных: {}", value);
            out.write(value + "\r\n");
            out.flush();
        } catch (IOException e) {
            log.error("Ошибка при отправке данных: {}", e.getMessage(), e);
            eventListener.onException(this, e);
            disconnect();
        }
    }

    private synchronized void disconnect() {
        log.debug("Закрытие соединения: {}", socket.getRemoteSocketAddress());
        thread.interrupt();
        try {
            socket.close();
        } catch (IOException e) {
            log.error("Ошибка при закрытии соединения: {}", e.getMessage(), e);
            eventListener.onException(this, e);
        }
    }

    @Override
    public String toString() {
        return "TCPConnection: " + socket.getInetAddress() + ": " + socket.getPort();
    }
}