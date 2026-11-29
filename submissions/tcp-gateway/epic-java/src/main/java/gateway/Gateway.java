package gateway;

import Router.Router;
import utils.Config;
import utils.ErrorFrame;
import utils.RequestFrame;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Gateway {
    private static Logger logger = Logger.getLogger(Router.class.getName());
    volatile static ServerSocket serverSocket;

    public static void main(String[] args) {
        try {
            logger.log(Level.INFO, "Starting gateway");
            Config config = new Config();
            logger.log(Level.INFO, "Created Config");

            Router router = new Router();
            logger.log(Level.INFO, "Created Router");

            ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
            logger.log(Level.INFO, "Created Scheduled ExecutorService");


            serverSocket = new ServerSocket(config.PORT);
            logger.log(Level.INFO, "Socket Listening on port", serverSocket.getLocalPort());

            // Reload system configs every 5 seconds
            // according to java logic, this needs to be it's own class. Man refactoring after another factor?
            scheduler.scheduleAtFixedRate(() -> {
                logger.log(Level.INFO, "ReHydrating Configs");
                try {
                    config.reload();
                    router.reload();
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Failed to reload configs", e);
                    throw new RuntimeException(e);
                }

                try {
                    if (serverSocket.getLocalPort() != config.PORT) {
                        // Request here will fail, on the old socket-server
                        logger.info("ReHydrating SocketServer");
                        logger.log(Level.INFO, "Old SocketServer is on port", serverSocket.getLocalPort());
                        logger.log(Level.INFO, "Expecting new SocketServer on port", config.PORT);
                        ServerSocket tempServerSocket = new ServerSocket(config.PORT);

                        if (serverSocket != null && !serverSocket.isClosed()) {
                            logger.info("Closing Old SocketServer");
                            serverSocket.close();
                        }
                        serverSocket = tempServerSocket;
                        logger.log(Level.INFO, "New SocketServer is on port", serverSocket.getLocalPort());
                    }
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Failed to restart SocketServer on a new Port", e);
                    throw new RuntimeException(e);
                }
            }, 5, 5, TimeUnit.SECONDS);


            ExecutorService threadPool = new ThreadPoolExecutor(
                    5,
                    10,
                    60L,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(100),
                    new ThreadPoolExecutor.AbortPolicy());
            logger.info("Created TCP thread Pool");

            while (true) {
                Socket socket = serverSocket.accept();
                threadPool.execute(() -> {
                    // refactor this back to handler will be nicer
                    try (socket) {
                        while (true) {
                            logger.log(Level.INFO, "Accepted Connection");
                            RequestFrame.FrameData request = RequestFrame.getByte(socket, config);
                            try {
                                byte[] response = router.redirect(request.request().target(), request.data(), config.BACKEND_TIME_OUT);
                                socket.getOutputStream().write(response);
                            } catch (Exception e) {
                                byte[] response = utils.ErrorFrame.errorResponseFrame(request.request().id(), "Error");
                                logger.log(Level.SEVERE, "Failed to redirect request", e);
                                socket.getOutputStream().write(response);
                            }
                        }
                    } catch (Exception e) {
                        logger.log(Level.WARNING, "Request fail to read", e);
                    }
                });
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    public void handleRequest(Socket socket) throws IOException {

    }
}
