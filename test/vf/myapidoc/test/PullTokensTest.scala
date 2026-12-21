package vf.myapidoc.test

import utopia.access.model.enumeration.Method.Get
import utopia.flow.util.logging.{Logger, SysErrLogger}
import utopia.vault.database.setup.SetupDbAccess
import vf.myapidoc.database.access.api.node.auth.AccessNodeAuthTypeLinks
import vf.myapidoc.util.Common._

/**
 * @author Mikko Hilpinen
 * @since 21.12.2026, v0.2
 */
object PullTokensTest extends App
{
	implicit val log: Logger = SysErrLogger
	
	SetupDbAccess("myapidoc", enableUserInteraction = true).get
	
	cPool { implicit c =>
		val tokenLinks = AccessNodeAuthTypeLinks.detailed.active.ofNode(196).applyingToMethod(Get).pull
		println(s"${ tokenLinks.size } links:")
		tokenLinks.foreach { link => println(s" - ${ link.token.name }") }
	}
}
