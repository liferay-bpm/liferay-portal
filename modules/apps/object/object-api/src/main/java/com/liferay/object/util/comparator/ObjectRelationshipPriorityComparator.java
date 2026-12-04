/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.util.comparator;

import com.liferay.object.model.ObjectRelationship;
import com.liferay.portal.kernel.util.OrderByComparator;

/**
 * @author Mario Gomes
 */
public class ObjectRelationshipPriorityComparator
	extends OrderByComparator<ObjectRelationship> {

	public static final String ORDER_BY_ASC =
		"ObjectRelationship.priority ASC, " +
			"ObjectRelationship.objectRelationshipId ASC";

	public static final String ORDER_BY_DESC =
		"ObjectRelationship.priority DESC, " +
			"ObjectRelationship.objectRelationshipId DESC";

	public static final String[] ORDER_BY_FIELDS = {
		"priority", "objectRelationshipId"
	};

	public static ObjectRelationshipPriorityComparator getInstance(
		boolean ascending) {

		if (ascending) {
			return _INSTANCE_ASCENDING;
		}

		return _INSTANCE_DESCENDING;
	}

	@Override
	public int compare(
		ObjectRelationship objectRelationship1,
		ObjectRelationship objectRelationship2) {

		int value = Integer.compare(
			objectRelationship1.getPriority(),
			objectRelationship2.getPriority());

		if (value == 0) {
			value = Long.compare(
				objectRelationship1.getObjectRelationshipId(),
				objectRelationship2.getObjectRelationshipId());
		}

		if (_ascending) {
			return value;
		}

		return -value;
	}

	@Override
	public String getOrderBy() {
		if (_ascending) {
			return ORDER_BY_ASC;
		}

		return ORDER_BY_DESC;
	}

	@Override
	public String[] getOrderByFields() {
		return ORDER_BY_FIELDS;
	}

	@Override
	public boolean isAscending() {
		return _ascending;
	}

	private ObjectRelationshipPriorityComparator(boolean ascending) {
		_ascending = ascending;
	}

	private static final ObjectRelationshipPriorityComparator
		_INSTANCE_ASCENDING = new ObjectRelationshipPriorityComparator(true);

	private static final ObjectRelationshipPriorityComparator
		_INSTANCE_DESCENDING = new ObjectRelationshipPriorityComparator(false);

	private final boolean _ascending;

}