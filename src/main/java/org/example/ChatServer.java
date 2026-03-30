package org.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;

@SuppressWarnings("InfiniteLoopStatement")
public class ChatServer implements TCPConnectionListener {
    private static final Logger log = LoggerFactory.getLogger(ChatServer.class);

    public static void main(String[] args) {
        new ChatServer();
    }

    private final ArrayList<TCPConnection> connections = new ArrayList<>();

    private ChatServer() {
        log.info("Запуск сервера...");
        try (ServerSocket serverSocket = new ServerSocket(8189)) {
            log.info("Сервер слушает порт 8189");
            while (true) {
                try {
                    new TCPConnection(this, serverSocket.accept());
                    log.debug("Новое соединение установлено");
                } catch (IOException e) {
                    log.error("Ошибка при создании TCPConnection: {}", e.getMessage(), e);
                }
            }
        } catch (IOException e) {
            log.error("Критическая ошибка сервера: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public synchronized void onConnectionReady(TCPConnection tcpConnection) {
        connections.add(tcpConnection);
        String message = "Client connected: " + tcpConnection;
        log.info("Подключился клиент: {}", tcpConnection);
        sendToAllConnections(message);
    }

    @Override
    public synchronized void onReceiveString(TCPConnection tcpConnection, String value) {
        log.debug("Получено сообщение от {}: {}", tcpConnection, value);
        sendToAllConnections(value);
    }

    @Override
    public synchronized void onDisconnect(TCPConnection tcpConnection) {
        connections.remove(tcpConnection);
        String message = "Client disconnected: " + tcpConnection;
        log.info("Клиент отключился: {}", tcpConnection);
        sendToAllConnections(message);
    }

    @Override
    public void onException(TCPConnection tcpConnection, IOException e) {
        log.error("Исключение в TCPConnection {}: {}", tcpConnection, e.getMessage(), e);
    }

    private void sendToAllConnections(String value) {
        log.trace("Рассылка сообщения всем клиентам: {}", value);
        for (TCPConnection connection : connections) {
            connection.sendString(value);
        }
    }
}