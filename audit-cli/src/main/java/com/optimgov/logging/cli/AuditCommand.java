package com.optimgov.logging.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine;

/**
 * Commande principale avec subcommands
 */
@Command(
        name = "audit",
        description = "CLI pour gérer les logs auditables",
        version = "1.0.0",
        subcommands = {
                LogCommand.class,
                VerifyCommand.class,
                AuditAllCommand.class,
                AuditSourceCommand.class
        },
        mixinStandardHelpOptions = true
)
public class AuditCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("╔═══════════════════════════════════════════╗");
        System.out.println("║  Système de Journalisation Auditable      ║");
        System.out.println("║  Version: 1.0.0                           ║");
        System.out.println("╚═══════════════════════════════════════════╝");
        System.out.println("\nUtilisez 'audit --help' pour voir les commandes disponibles.");
    }
}