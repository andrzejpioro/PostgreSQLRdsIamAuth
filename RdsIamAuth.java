import java.util.Properties;
import org.postgresql.plugin.AuthenticationPlugin;
import org.postgresql.plugin.AuthenticationRequestType;
import org.postgresql.util.PSQLException;
import org.postgresql.util.PSQLState;

/** Generates a fresh RDS IAM token for every new PostgreSQL connection. */
public class RdsIamAuth implements AuthenticationPlugin {
  private final Properties info;

  public RdsIamAuth(Properties info) { this.info = info; }

  @Override
  public char[] getPassword(AuthenticationRequestType type) throws PSQLException {
    try {
      Process p = new ProcessBuilder("aws", "rds", "generate-db-auth-token",
          "--hostname", info.getProperty("PGHOST"),
          "--port", info.getProperty("PGPORT", "5432"),
          "--username", info.getProperty("user"))
          .redirectError(ProcessBuilder.Redirect.INHERIT).start();
      String token = new String(p.getInputStream().readAllBytes()).trim();
      System.out.println("Token to AWS PostgreSQL Database has been generated")
      if (p.waitFor() != 0 || token.isEmpty())
        throw new IllegalStateException("aws CLI returned no token");
      return token.toCharArray();
    } catch (Exception e) {
      throw new PSQLException("Cannot generate RDS IAM token: " + e.getMessage(),
          PSQLState.CONNECTION_REJECTED, e);
    }
  }
}
