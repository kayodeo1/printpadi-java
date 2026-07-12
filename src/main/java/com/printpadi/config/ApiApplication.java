package com.printpadi.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** Activates JAX-RS for the JSON endpoints the ported client-side JS calls. */
@ApplicationPath("/api")
public class ApiApplication extends Application {
}
