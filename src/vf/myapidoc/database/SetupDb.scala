package vf.myapidoc.database

import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Model
import utopia.flow.parse.file.FileExtensions._
import utopia.flow.parse.file.FileUtils
import utopia.flow.util.result.TryCatch
import utopia.scribe.core.controller.logging.Scribe
import utopia.scribe.core.model.enumeration.Severity.Recoverable
import utopia.scribe.core.util.logging.ScribeTryExtensions._
import utopia.vault.context.VaultContext
import utopia.vault.database.columnlength.ColumnLengthRules
import utopia.vault.database.setup.{SetupDbAccess, SetupDbStructure}
import utopia.vigil.database.VigilContext
import vf.myapidoc.util.Common
import vf.myapidoc.util.Common._

import java.nio.file.Path
import scala.util.{Failure, Success}

/**
 * Used for setting up DB access
 * @author Mikko Hilpinen
 * @since 22.12.2026, v0.2
 */
object SetupDb
{
	/**
	 * Sets up DB access
	 * @param rootPath Path to the application root directory. Default = current working directory.
	 * @param consoleMode Whether this function is called from the console
	 * @return Whether the DB is now accessible
	 */
	def apply(rootPath: Path = FileUtils.workingDirectory, consoleMode: Boolean = false) = {
		implicit val scribe: Scribe = newScribe("Setup.DB").variant("console", consoleMode)
		SetupDbAccess("myapidoc", trySystemd = !consoleMode, enableUserInteraction = consoleMode) match {
			case TryCatch.Success(_, failures) =>
				failures.logWith("Partial failures while setting up DB access", subContext = "partialFailures",
					severity = Recoverable)
				
				// Sets up Vault context
				val vaultContext = VaultContext(exc, cPool, dbName, MyApiDocTables, scribe.in("context.Vault"))
				
				// Sets up the DB structure, if needed
				cPool
					.tryWith { implicit c =>
						SetupDbStructure.fromDirectoryIfNeeded(Common.dbName, rootPath/"data/sql",
							Vector("scribe", "vigil", "my-api-doc"))
					}
					.flatten match
				{
					case Success(wasInitialized) =>
						if (wasInitialized)
							scribe.in("structure.success").info("DB structure was initialized")
						VigilContext.setup(vaultContext)
						
						// Loads column-length rules
						val columnLengthRulesPath: Path = rootPath/"data/length-rules"
						if (columnLengthRulesPath.exists)
							ColumnLengthRules.loadFrom(columnLengthRulesPath, dbName)
								.logWith("Failure(s) while loading column-length rules", subContext = "loadColumnLengthRules")
						else
							scribe.in("loadColumnLengthRules.notFound").recoverable(
								"Column length-rules were not found from the disk",
								Model.from("dir" -> columnLengthRulesPath.toJson))
						
						true
						
					case Failure(error) =>
						scribe.in("structure")(error, "Failed to set up DB structure")
						false
				}
			case TryCatch.Failure(error) =>
				scribe(error, "Couldn't set up DB access")
				false
		}
	}
}
