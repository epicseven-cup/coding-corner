package Router;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.Route;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Router {

    // Need to mark it as volatile to make sure the reload function will not create any race condition
    private volatile HashMap<String, Route> table;
    private static final Logger logger = Logger.getLogger(Router.class.getName());

    public Router() {

        try {
            loadRoutes();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void loadRoutes() throws Exception {

        String routerPath = System.getenv("GATEWAY_ROUTERS");
        if (routerPath == null) {
            throw  new RuntimeException("GATEWAY_ROUTERS environment variable is not set");
        }
        ObjectMapper mapper = new ObjectMapper();
        File routerFile = new File(routerPath);
        HashMap<String, String> parsedTable = mapper.readValue(routerFile, new TypeReference<>() {});
        for (String key : this.table.keySet()) {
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
        if (routeObject == null) {
            logger.log(Level.WARNING, "Route " + route + " not found");
            throw  new RuntimeException("Route " + route + " not found");
        }
        return this.table.get(route);
    }

    public void reload() throws Exception {
        loadRoutes();
    }
}
