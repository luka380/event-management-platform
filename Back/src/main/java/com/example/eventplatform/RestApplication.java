package com.example.eventplatform;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/** The WAR is served under /api, see jboss-web.xml. */
@ApplicationPath("/")
public class RestApplication extends Application {
}
