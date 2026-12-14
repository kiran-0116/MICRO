package com.vetclinic;

import com.vetclinic.auth.AuthManager;
import com.vetclinic.store.ClinicStore;
import com.vetclinic.web.VetClinicServer;

import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = 8080;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        Path dataDir = Paths.get("data");
        ClinicStore store = new ClinicStore(dataDir);
        AuthManager auth = new AuthManager(dataDir);

        VetClinicServer server = new VetClinicServer(store, auth, port);
        server.start();

        System.out.println("====================================================");
        System.out.println(" Veterinary Clinic Pet Treatment & Vaccination Book");
        System.out.println(" Running at: http://localhost:" + port);
        System.out.println(" Data directory: " + dataDir.toAbsolutePath());
        System.out.println(" Press Ctrl+C to stop.");
        System.out.println("====================================================");
    }
}
