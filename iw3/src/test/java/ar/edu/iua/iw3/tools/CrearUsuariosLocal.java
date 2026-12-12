package ar.edu.iua.iw3.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Herramienta local de un solo uso, no código de producción: crea (si no
 * existen todavía) un usuario con ROLE_OPERADOR y uno con ROLE_SUPERVISOR
 * en la base configurada, con la contraseña hasheada igual que lo haría
 * la aplicación real (BCryptPasswordEncoder, misma dependencia que ya usa
 * el proyecto). No se agrega ningún endpoint de alta de usuarios: la
 * aplicación real sigue sin tener una API de registro, igual que antes.
 *
 * No imprime ninguna contraseña ni hash, ni los recibe por línea de
 * comandos (quedarían en el historial de la shell): los lee desde un
 * archivo local de formato "usuario:contraseña" por línea, pensado para
 * no versionarse nunca (ver tools/README.md para el ejemplo de archivo).
 *
 * Uso (desde iw3/, con la misma JDK/variables que usa el backend):
 *   javac -cp "target/classes:$(cat /tmp/iw3-cp.txt)" -d target/test-classes \
 *     src/test/java/ar/edu/iua/iw3/tools/CrearUsuariosLocal.java
 *   java -cp "target/classes:target/test-classes:$(cat /tmp/iw3-cp.txt)" \
 *     ar.edu.iua.iw3.tools.CrearUsuariosLocal ruta/al/archivo-credenciales.txt
 *
 * El archivo de credenciales debe tener exactamente dos líneas, en este
 * orden, sin espacios extra:
 *   operador:usuario_operador:contraseña_operador
 *   supervisor:usuario_supervisor:contraseña_supervisor
 *
 * Toma la URL/usuario/contraseña de base de datos de las mismas variables
 * de entorno que usa la aplicación (SPRING_DATASOURCE_URL o, si no está
 * definida, la de application-mysqldev.properties con los valores de
 * entorno DB_USERNAME/DB_PASSWORD), para no duplicar esa configuración.
 */
public final class CrearUsuariosLocal {

	private CrearUsuariosLocal() {
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 1) {
			System.err.println("Uso: CrearUsuariosLocal <archivo-credenciales>");
			System.exit(1);
		}

		List<String> lineas = Files.readAllLines(Path.of(args[0]));
		if (lineas.size() != 2) {
			System.err.println("El archivo debe tener exactamente 2 lineas (operador y supervisor).");
			System.exit(1);
		}

		String jdbcUrl = System.getenv().getOrDefault("DB_JDBC_URL",
				"jdbc:mysql://localhost:3306/iw3_2026?createDatabaseIfNotExist=true&verifyServerCertificate=false&useSSL=false&allowPublicKeyRetrieval=true");
		String dbUser = requireEnv("DB_USERNAME");
		String dbPass = requireEnv("DB_PASSWORD");

		BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

		try (Connection conn = DriverManager.getConnection(jdbcUrl, dbUser, dbPass)) {
			conn.setAutoCommit(false);
			try {
				for (String linea : lineas) {
					String[] partes = linea.split(":", 3);
					if (partes.length != 3) {
						throw new IllegalArgumentException(
								"Formato invalido en una linea del archivo (se esperaba rol:usuario:contraseña).");
					}
					String rol = partes[0].trim().equalsIgnoreCase("operador") ? "ROLE_OPERADOR"
							: partes[0].trim().equalsIgnoreCase("supervisor") ? "ROLE_SUPERVISOR" : null;
					if (rol == null) {
						throw new IllegalArgumentException("Rol desconocido (se esperaba 'operador' o 'supervisor').");
					}
					String username = partes[1].trim();
					String password = partes[2];
					crearUsuarioConRol(conn, encoder, username, password, rol);
				}
				conn.commit();
			} catch (Exception e) {
				conn.rollback();
				throw e;
			}
		}
		System.out.println("Listo. No se imprime ningun usuario/contraseña/hash.");
	}

	private static void crearUsuarioConRol(Connection conn, BCryptPasswordEncoder encoder, String username,
			String password, String roleName) throws Exception {
		Long idUsuarioExistente = buscarId(conn, "SELECT id_user FROM users WHERE username = ?", username);
		if (idUsuarioExistente != null) {
			System.out.println("El usuario ya existe, no se modifica (username omitido en este mensaje).");
			return;
		}

		Long idRol = buscarId(conn, "SELECT id FROM roles WHERE name = ?", roleName);
		if (idRol == null) {
			try (PreparedStatement ps = conn.prepareStatement(
					"INSERT INTO roles (name, description) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
				ps.setString(1, roleName);
				ps.setString(2, "Rol de prueba local (" + roleName + ")");
				ps.executeUpdate();
				try (ResultSet rs = ps.getGeneratedKeys()) {
					rs.next();
					idRol = rs.getLong(1);
				}
			}
		}

		String hash = encoder.encode(password);
		long idUsuario;
		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO users (username, password, email, account_non_expired, account_non_locked, "
						+ "credentials_non_expired, enabled) VALUES (?, ?, ?, 1, 1, 1, 1)",
				Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, username);
			ps.setString(2, hash);
			ps.setString(3, username + "@local.invalid");
			ps.executeUpdate();
			try (ResultSet rs = ps.getGeneratedKeys()) {
				rs.next();
				idUsuario = rs.getLong(1);
			}
		}

		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO userroles (id_user, id_role) VALUES (?, ?)")) {
			ps.setLong(1, idUsuario);
			ps.setLong(2, idRol);
			ps.executeUpdate();
		}
	}

	private static Long buscarId(Connection conn, String sql, String valor) throws Exception {
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, valor);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		}
	}

	private static String requireEnv(String nombre) {
		String valor = System.getenv(nombre);
		if (valor == null || valor.isBlank()) {
			System.err.println("Falta la variable de entorno " + nombre + ".");
			System.exit(1);
		}
		return valor;
	}
}
