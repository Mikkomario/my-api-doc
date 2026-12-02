package vf.myapidoc.database.reader.api

import utopia.access.model.enumeration.Method
import utopia.vault.model.enumeration.SelectTarget
import utopia.vault.model.immutable.{Row, Table}
import utopia.vault.nosql.read.DbReader
import utopia.vault.nosql.read.parse.ParseGroupedRows
import utopia.vault.sql.SqlTarget
import vf.myapidoc.database.storable.api.{DocumentedApiNodeDbModel, ApiNodeMethodImplementationDbModel}
import vf.myapidoc.model.response.ApiNodeSummary

import scala.util.{Success, Try}

/**
 * Used for pulling API node summaries from the DB.
 * NB: Only includes active method implementations.
 * @author Mikko Hilpinen
 * @since 01.12.2026, v0.2
 */
object ApiNodeSummaryDbReader extends DbReader[Seq[ApiNodeSummary]] with ParseGroupedRows[ApiNodeSummary]
{
	// ATTRIBUTES   -----------------------
	
	private val node = DocumentedApiNodeDbModel
	private val implementation = ApiNodeMethodImplementationDbModel
	
	override val target: SqlTarget = node.table.join(implementation.toActiveJoin)
	override val selectTarget: SelectTarget = Vector(node.id, node.name, node.description,
		implementation.method, implementation.id, implementation.description)
	
	
	// IMPLEMENTED  -----------------------
	
	override def table: Table = node.table
	override def tables: Seq[Table] = target.tables
	
	override def parseGroup(rows: Seq[Row]): Try[ApiNodeSummary] = {
		val primary = rows.head
		Success(ApiNodeSummary(id = primary(node.id).getInt, name = primary(node.name).getString,
			description = primary(node.description).getString,
			methods = rows.map { row =>
				(Method(row(implementation.method).getString), row(implementation.id).getInt,
					row(implementation.description).getString)
			}))
	}
}
