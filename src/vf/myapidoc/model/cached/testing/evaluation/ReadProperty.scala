package vf.myapidoc.model.cached.testing.evaluation

import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.model.immutable.Value
import utopia.flow.generic.model.mutable.DataType.StringType
import vf.myapidoc.controller.testing.TestContext
import vf.myapidoc.util.ValueUtils

/**
 * Evaluates the value of a value's property
 * @author Mikko Hilpinen
 * @since 29.10.2026, v0.1
 */
case class ReadProperty(from: TestEvaluation, key: String) extends TestEvaluation
{
	// IMPLEMENTED	--------------------
	
	override def toString = s"$from.$key"
	
	override def sensitive(implicit context: TestContext): Boolean = from.sensitive || context.isSensitive(key)
	
	override def run()(implicit context: TestContext): Value = {
		val origin = from.run()
		// By default, looks for a model property value
		val default = origin(key)
		if (default.nonEmpty)
			default
		// Case: No property value specified => Checks for a custom key
		else
			key.toLowerCase match {
				case "isempty" | "empty" => ValueUtils.valueIsEmpty(origin)
				case "nonempty" | "isdefined" | "defined" => !ValueUtils.valueIsEmpty(origin)
				case "size" | "length" =>
					if (origin.isOfType(StringType))
						origin.getString.length
					else
						origin.getVector.size
				case "head" | "first" =>
					if (origin.isOfType(StringType))
						origin.getString.take(1)
					else
						origin.getVector.headOption
				case other =>
					other.int match {
						case Some(index) => origin.getVector.lift(index).getOrElse(Value.empty)
						case None => default
					}
			}
	}
}
