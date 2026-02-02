package com.ple;

import com.ple.cleaning.DataCleaningJob;
import com.ple.edges.EdgeJob;
import com.ple.nodes.NodeJob;
import com.ple.stats.StatJob;
import com.ple.utils.WhitelistBuilder;

public class MainApp {
    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("--help")) {
            printHelp();
            return;
        }

        String command = args[0];
        String[] subArgs = new String[args.length - 1];
        System.arraycopy(args, 1, subArgs, 0, subArgs.length);

        try {
            switch (command) {
                case "clean":
                    DataCleaningJob.main(subArgs);
                    break;

                case "nodes":
                    NodeJob.main(subArgs);
                    break;

                case "edges":
                    EdgeJob.main(subArgs);
                    break;

                case "whitelist":
                    WhitelistBuilder.main(subArgs);
                    break;

                case "stats":
                    StatJob.main(subArgs);
                    break;

                default:
                    System.err.println("Unknown command: " + command);
                    printHelp();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void printHelp() {
        System.out.println("Usage: MainApp <command> [args...]");
        System.out.println("Commands:");
        System.out.println("  clean <input> <output> <mode>        - Run data cleaning. Mode: 'clean' or 'duplicates'");
        System.out.println("  nodes <input> <whitelist> <output>  - Generate nodes from archetypes");
        System.out.println("  edges <input> <whitelist> <output>  - Generate edges between archetypes");
        System.out.println("  whitelist <input> <output> <threshold> - Generate whitelist");
        System.out.println("  countall <edges_input> <output>      - Compute total matches N_all");
        System.out.println("  stats <edges_input> <nodes_input> <N_all> <output> - Generate statistical validation output");
        System.out.println("  --help                               - Show this help");
    }
}
