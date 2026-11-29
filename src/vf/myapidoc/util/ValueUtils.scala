package vf.myapidoc.util

import utopia.flow.generic.model.immutable.Value
import utopia.flow.generic.model.mutable.DataType.{ModelType, PairType, StringType, VectorType}

/**
 * Provides utility functions for generic values
 * @author Mikko Hilpinen
 * @since 29.11.2026, v0.1
 */
object ValueUtils
{
	/**
	 * @param value A value
	 * @return Whether that value is effectively empty
	 */
	def valueIsEmpty(value: Value) = value.isEmpty || (value.dataType match {
		case StringType => value.getString.isEmpty
		case VectorType => value.getVector.isEmpty
		case PairType => value.getPair.isEmpty
		case ModelType => !value.getModel.nonEmptyPropertiesIterator.hasNext
		case _ => false
	})
}
