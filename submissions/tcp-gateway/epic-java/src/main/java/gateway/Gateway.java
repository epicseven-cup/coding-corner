package gateway;

import Router.Router;
import utils.Config;

import java.net.ServerSocket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Gateway {
    private static Logger logger = Logger.getLogger(Router.class.getName());
    volatile ServerSocket serverSocket;

    public void main(String[] args){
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
            scheduler.schedule(() -> {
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
                        logger.log(Level.INFO, "Old SocketServer is on port", serverSocket.getLocalPort() );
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
            }, 5, TimeUnit.SECONDS);


            ExecutorService threadPool = Executors.newCachedThreadPool();
            logger.info("Created TCP thread Pool");

            while (true) {
                java.net.Socket socket = serverSocket.accept();
                threadPool.execute(() -> {

                });
            }









        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
