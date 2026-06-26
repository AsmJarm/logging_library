package com.optimgov.logging.cli;

import picocli.CommandLine;

/**
 * Point d'entrée principal du CLI
 */
public class AuditCli {

    public static void main(String[] args) {
        CommandLine cmd = new CommandLine(new AuditCommand());
        cmd.setExecutionExceptionHandler((ex, cmd_, parseResult) -> {
            System.err.println("❌ Erreur: " + ex.getMessage());
            ex.printStackTrace();
            return 1;
        });

        int exitCode = cmd.execute(args);
        System.exit(exitCode);
    }
}
