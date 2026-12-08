package com.dai;

import io.javalin.Javalin;

/** Point d'entrée de l'application : démarre le serveur HTTP Javalin. */
public class Main {

  /** Port par défaut, surchargeable avec la variable d'environnement PORT. */
  public static final int DEFAULT_PORT = 8080;

  public static void main(String[] args) {
    int port = getPort();
    createApp().start(port);
  }

  /** Crée et configure l'application Javalin (sans la démarrer). */
  public static Javalin createApp() {
    return Javalin.create(
        config -> {
          config.routes.get("/", ctx -> ctx.result("PW3 API is running"));
        });
  }

  private static int getPort() {
    String port = System.getenv("PORT");
    if (port == null || port.isBlank()) {
      return DEFAULT_PORT;
    }
    try {
      return Integer.parseInt(port);
    } catch (NumberFormatException e) {
      System.err.println("PORT invalide (" + port + "), utilisation de " + DEFAULT_PORT);
      return DEFAULT_PORT;
    }
  }
}
