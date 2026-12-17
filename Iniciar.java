import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.io.*;

class Iniciar {
  static final List<Process> servers = new java.util.concurrent.CopyOnWriteArrayList<>();

  public static void main(String[] args) throws Exception {
    for (int port : new int[]{8081,8080}) {
      try (var probe = new ServerSocket(port,1,InetAddress.getByName("127.0.0.1"))) {
        // Verificar antes de iniciar los dos procesos.
      } catch (IOException error) {
        throw new IOException("Puerto ocupado: " + port + ". Comprueba si Chloro ya esta activo.");
      }
    }
    String password = System.getenv("CHLORO_DEMO");
    if (!Files.exists(Path.of("accounts/data/accounts.mv.db")) && password == null) {
      if(System.console()==null) throw new IOException("Abre Iniciar.cmd en una consola.");
      char[] secret = System.console().readPassword("Elige una clave ficticia de 8 a 100 caracteres para las cuatro cuentas demo: ");
      if(secret==null) return;
      password = new String(secret);
      Arrays.fill(secret,' ');
    }
    if (password!=null && (password.isBlank() || password.length()<8 || password.length()>100)) {
      throw new IllegalArgumentException("La clave debe tener de 8 a 100 caracteres.");
    }
    Runtime.getRuntime().addShutdownHook(new Thread(() -> servers.forEach(Process::destroy)));
    start("accounts",password);
    start("monitor",null);
    Thread.sleep(2000);
    System.out.println("Chloro listo. Cuentas 8081 y monitoreo 8080.");
    System.out.println("administrador@chloro.test | supervisor@chloro.test | jefatura@chloro.test | operario@chloro.test");
    System.out.println("Usa la clave elegida al iniciar por primera vez. Deja abierta esta ventana. Ctrl+C para salir.");
    while (servers.stream().allMatch(Process::isAlive)) Thread.sleep(1500);
    throw new IOException("Uno de los servicios se detuvo. Revisa server.log en su carpeta.");
  }

  static void start(String name,String password) throws Exception {
    var dir = Path.of(name);
    var target = dir.resolve("target");
    if(!Files.isDirectory(target)) throw new IOException("Primero ejecuta mvn package en " + name);
    try(var files=Files.list(target)) {
      var jar=files.filter(p->p.toString().endsWith(".jar")).findFirst().orElseThrow().toAbsolutePath();
      var log=dir.resolve("server.log");
      var command=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
          "-Xmx256m","-jar",jar.toString()).directory(dir.toFile()).redirectErrorStream(true).redirectOutput(log.toFile());
      command.environment().remove("CHLORO_DEMO");
      if(password!=null) command.environment().put("CHLORO_DEMO",password);
      var child=command.start();
      servers.add(child);
      System.out.println("Iniciando "+name+"...");
      for(int i=0;i<90 && child.isAlive();i++) {
        Thread.sleep(1000);
        if(new String(Files.readAllBytes(log)).contains("Started ChloroApplication")) return;
      }
      throw new IOException("No inicio "+name+". Revisa "+log);
    }
  }
}
