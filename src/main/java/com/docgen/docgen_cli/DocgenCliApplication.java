package com.docgen.docgen_cli;

import com.docgen.docgen_cli.commands.DocGenCommand;
import picocli.CommandLine;

/**
 * Main DocGen CLI Application with Professional Command Line Interface
 */
public class DocgenCliApplication {

	public static void main(String[] args) {
		// Create PicoCLI command line with our DocGenCommand
		CommandLine cli = new CommandLine(new DocGenCommand());

		// Configure CLI appearance
		cli.setColorScheme(CommandLine.Help.defaultColorScheme(CommandLine.Help.Ansi.AUTO));

		// Execute the command and exit with the appropriate code
		int exitCode = cli.execute(args);
		System.exit(exitCode);
	}
}
