package vf.myapidoc.controller.api

import utopia.vigil.model.cached.scope.ScopeTarget

/**
 * Contains scopes for the API
 * @author Mikko Hilpinen
 * @since 21.12.2026, v0.2
 */
object ApiScope
{
	/**
	 * The developer access scope
	 */
	val dev = ScopeTarget("dev")
	/**
	 * Restricted access scope for admins only
	 */
	val admin = ScopeTarget("admin")
	/**
	 * Unrestricted or lightly restricted access scope for documentation read access.
	 */
	val public = ScopeTarget("public")
}
