package vf.myapidoc.controller.console

import utopia.flow.collection.immutable.{Pair, Single}
import utopia.flow.time.TimeExtensions._
import utopia.flow.util.console.ConsoleExtensions._
import utopia.flow.util.console.{ArgumentSchema, Command}
import utopia.flow.view.template.Extender
import utopia.scribe.core.controller.logging.Scribe
import utopia.vigil.database.access.scope.AccessScopes
import utopia.vigil.database.store.TokenDb
import vf.myapidoc.controller.api.ApiScope
import vf.myapidoc.database.access.api.AccessApis
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenTypes
import vf.myapidoc.database.store.DocApiDb
import vf.myapidoc.util.Common._

import scala.io.StdIn

/**
 * Provides console commands for setting up the documentation API
 * @author Mikko Hilpinen
 * @since 21.12.2026, v0.2
 */
object ApiCommands extends Extender[(String, Seq[Command])]
{
	// ATTRIBUTES   ----------------------------
	
	private implicit val scribe: Scribe = newScribe("console.Commands.API")
	
	private val setupC = Command.withoutArguments("setup", help = "Sets up the API authorization system") {
		cPool.logging { implicit c =>
			if (AccessScopes.root.isEmpty) {
				val (devToken, devTokenEntry, devTemplate) = TokenDb.setupDeveloperKey(ApiScope.dev,
					Vector(Pair("dev", "admin"), Pair("admin", "public")), devTokenName = "developer.first")
				
				val adminTokenTemplate = TokenDb.createApiKeyTemplate(Single(ApiScope.admin), "admin",
					parentCanRevoke = true)
				val publicTokenTemplate = TokenDb.createApiKeyTemplate(Single(ApiScope.public), "public",
					parentCanRevoke = true)
				
				val adminSwapTemplate = TokenDb.createSwapTemplateFor(adminTokenTemplate.id, 7.days,
					name = "admin.swap")
				
				TokenDb.giveGrantRight(devTemplate.id, adminTokenTemplate.id)
				TokenDb.giveGrantRight(devTemplate.id, adminSwapTemplate.id)
				TokenDb.giveGrantRight(devTemplate.id, publicTokenTemplate.id)
				TokenDb.giveGrantRight(adminTokenTemplate.id, publicTokenTemplate.id)
				
				val adminToken = TokenDb.createToken(adminTokenTemplate, Some(devTokenEntry.id), "admin.first")._1
				val publicToken = TokenDb.createToken(publicTokenTemplate, Some(devTokenEntry.id), "public.first")._1
				
				println(s"Initial tokens:\n- Developer: $devToken\n- Admin: $adminToken\n- Public: $publicToken\nStore these in a secure location.")
			}
			else
				println("Authorization system already set up")
		}
	}
	private val restrictC = Command("restrict", help = "Restricts API doc access to specific scopes / tokens")(
		ArgumentSchema("api", help = "Name of the affected API", defaultDescription = "Selected")) {
		args =>
			cPool.logging { implicit c =>
				resolveApi(args("api")).foreach { api =>
					println("\nWhich token types should be restricted?")
					val tokensToRestrict = StdIn
						.selectMany(AccessDocumentedAuthTokenTypes.active.forApi(api.id).pull.map { t => t -> t.name },
							"tokens", "restrict")
					
					if (tokensToRestrict.nonEmpty) {
						println("\nWhich scope should be granted access to these tokens?")
						StdIn.selectFrom(AccessScopes.pull.map { s => s -> s.key }).foreach { scope =>
							DocApiDb.storeAccessRestrictions(tokensToRestrict.map { _.id -> scope.id })
							println("Access successfully restricted")
						}
					}
				}
			}
	}
	/**
	 * Makes a specific API the default API
	 */
	private val setDefaultC = Command("default:set", help = "Specifies the default API")(
		ArgumentSchema("api-name", "api", help = "Name of the API to set as default", defaultDescription = "Selected")) {
		args =>
			cPool.logging { implicit c =>
				resolveApi(args("api-name")).foreach { api =>
					if (api.isDefault)
						println(s"${ api.name } is already the default API")
					else {
						AccessApis.root.areDefaults.set(false)
						api.access.isDefault.set(true)
						println(s"${ api.name } is now the default API")
					}
				}
			}
	}
	
	override val wrapped: (String, Seq[Command]) = "api" -> Vector(setupC, restrictC, setDefaultC)
}
