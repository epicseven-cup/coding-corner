package Router;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.Route;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Router {

    // Need to mark it as volatile to make sure the reload function will not create any race condition
    private volatile HashMap<String, Route> table = new HashMap<>();
    private static final Logger logger = Logger.getLogger(Router.class.getName());

    public Router() {
        try {
            loadRoutes();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void loadRoutes() throws Exception {

        String routerPath = System.getenv("GATEWAY_ROUTES");
        if (routerPath == null) {
            throw  new RuntimeException("GATEWAY_ROUTES environment variable is not set");
        }
        ObjectMapper mapper = new ObjectMapper();
        File routerFile = new File(routerPath);
        logger.info("Loading routes from " + routerFile.getAbsolutePath());
        HashMap<String, String> parsedTable = mapper.readValue(routerFile, new TypeReference<>() {});
        for (Map.Entry<String, String> entry : parsedTable.entrySet()) {
            logger.info("Route: " + entry.getKey() + " -> " + entry.getValue());
        }
        for (String key : parsedTable.keySet()) {
            String endpoint  = parsedTable.get(key);
            String[] parsedEndpoint = endpoint.split(":");
            if (parsedEndpoint.length != 2) {
                logger.warning("Invalid parsed endpoint Found" + endpoint);
                throw new IOException("Invalid route endpoint " + endpoint);
            }

            String host = parsedEndpoint[0];
            int port = Integer.parseInt(parsedEndpoint[1]);
            Route route = new Route(host, port);
            this.table.put(key, route);
            logger.log(Level.FINEST, "Added route " + key + " to table " + this.table);
        }

    }

    public Route get(String route) {
        Route routeObject = this.table.get(route);
        logger.log(Level.INFO, "Hello", this.table.keySet().toString());
        if (routeObject == null) {
            logger.log(Level.WARNING, "Route " + route + " not found");
            throw  new RuntimeException("Route " + route + " not found");
        }
        return this.table.get(route);
    }

    public void reload() throws Exception {
        loadRoutes();
    }

    public byte[] redirect(String target, byte[] request, int timeout) throws IOException {
        Socket socket = null;
        Route route = null;
        try {
            route = get(target);
            socket = new Socket(route.host(), route.port());
            socket.setSoTimeout(timeout);

            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());
            out.write(request);
            out.flush();

            int size = in.readInt();
            byte[] response = new byte[size];
            in.readFully(response);

            socket.close();
            return ByteBuffer.allocate(4 + response.length).putInt(response.length).put(response).array();
        } catch (Exception e) {
            logger.log(Level.WARNING, "Route " + target + " failed to redirect to " + route, e);
            if (socket != null) {
                socket.close();
            }
            throw  new IOException("Route " + target + " failed to redirect to " + route, e);
        }
    }
}
