package vf.myapidoc.controller.console

import utopia.flow.async.context.CloseHook
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.parse.file.FileExtensions._
import utopia.flow.time.TimeExtensions._
import utopia.flow.util.console.Console
import utopia.flow.util.result.TryCatch
import utopia.scribe.core.controller.logging.Scribe
import utopia.scribe.core.model.enumeration.Severity.Recoverable
import utopia.scribe.core.util.logging.ScribeTryExtensions._
import utopia.vault.database.columnlength.ColumnLengthRules
import utopia.vault.database.setup.SetupDbAccess
import vf.myapidoc.util.Common._

import java.nio.file.Path
import scala.util.{Failure, Success, Try}

/**
 * Console application for this project
 * @author Mikko Hilpinen
 * @since 26.10.2026, v0.1
 */
object MyApiDocConsole extends App
{
	// ATTRIBUTES   ---------------------
	
	private implicit val scribe: Scribe = newScribe("Console")
	
	
	// APP CODE -------------------------
	
	private val wasSuccess = SetupDbAccess("myapidoc", enableUserInteraction = true) match {
		case TryCatch.Success(_, failures) =>
			failures.logWith("Partial failures while setting up DB access",
				subContext = "setup.DB.access.partialFailures", severity = Recoverable)
			
			// Loads column-length rules (WET WET)
			val columnLengthRulesPath: Path = "data/length-rules"
			if (columnLengthRulesPath.exists)
				ColumnLengthRules.loadFrom(columnLengthRulesPath, dbName)
					.logWith("Failure(s) while loading column-length rules", subContext = "loadColumnLengthRules")
			else
				scribe.in("loadColumnLengthRules.notFound").recoverable(
					"Column length-rules were not found from the disk",
					Model.from("dir" -> columnLengthRulesPath.toJson))
			
			val commandsP = TestCommands.pointer.map { testCommands =>
				Map(DocCommands, ApiCommands, "test" -> testCommands)
			}
			val console = Console.namespaced(commandsP, "\nPlease specify the next command: ",
				closeCommandName = "exit", listAvailableCommands = true)
			Try { console.run() } match {
				case Success(_) => true
				case Failure(error) =>
					scribe(error, "Unexpected failure while running the console")
					false
			}
		
		case TryCatch.Failure(error) =>
			scribe.in("setup.DB.access")(error, "Couldn't access the database")
			false
	}
	
	CloseHook.maxShutdownTime = 25.seconds
	CloseHook.shutdown()
	println("Bye!")
	System.exit(if (wasSuccess) 0 else 1)
}
