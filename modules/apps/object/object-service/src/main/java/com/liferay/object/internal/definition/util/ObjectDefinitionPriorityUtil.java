/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.definition.util;

import com.liferay.object.exception.ObjectFieldPriorityException;
import com.liferay.object.exception.ObjectFieldSystemException;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldTable;
import com.liferay.object.model.ObjectRelationshipTable;
import com.liferay.object.service.persistence.ObjectFieldPersistence;
import com.liferay.object.service.persistence.ObjectRelationshipPersistence;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.List;

/**
 * @author Mario Gomes
 */
public class ObjectDefinitionPriorityUtil {

	public static int getMaxMetadataPriority(
		long objectDefinitionId,
		ObjectFieldPersistence objectFieldPersistence) {

		List<Integer> objectFieldPriorities = objectFieldPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					ObjectFieldTable.INSTANCE.priority
				).as(
					"maxPriority"
				)
			).from(
				ObjectFieldTable.INSTANCE
			).where(
				ObjectFieldTable.INSTANCE.objectDefinitionId.eq(
					objectDefinitionId
				).and(
					ObjectFieldTable.INSTANCE.name.in(
						JSONUtil.toStringArray(
							ObjectFieldUtil.
								getMetadataObjectFieldNamesJSONArray()))
				)
			));

		return GetterUtil.getInteger(objectFieldPriorities.get(0));
	}

	public static int getNextPriority(
		long objectDefinitionId, ObjectFieldPersistence objectFieldPersistence,
		ObjectRelationshipPersistence objectRelationshipPersistence) {

		List<Integer> objectFieldPriorities = objectFieldPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					ObjectFieldTable.INSTANCE.priority
				).as(
					"maxPriority"
				)
			).from(
				ObjectFieldTable.INSTANCE
			).where(
				ObjectFieldTable.INSTANCE.objectDefinitionId.eq(
					objectDefinitionId)
			));
		List<Integer> objectRelationshipPriorities =
			objectRelationshipPersistence.dslQuery(
				DSLQueryFactoryUtil.select(
					DSLFunctionFactoryUtil.max(
						ObjectRelationshipTable.INSTANCE.priority
					).as(
						"maxPriority"
					)
				).from(
					ObjectRelationshipTable.INSTANCE
				).where(
					ObjectRelationshipTable.INSTANCE.objectDefinitionId1.eq(
						objectDefinitionId)
				));

		int priority = Math.max(
			GetterUtil.getInteger(objectFieldPriorities.get(0)),
			GetterUtil.getInteger(objectRelationshipPriorities.get(0)));

		return priority + 1000;
	}

	public static void validateObjectFieldPriority(
			String name, ObjectDefinition objectDefinition,
			ObjectField objectField,
			ObjectFieldPersistence objectFieldPersistence, Integer priority)
		throws PortalException {

		if ((priority == null) ||
			((objectField != null) &&
			 (objectField.getPriority() == priority))) {

			return;
		}

		if (objectDefinition.isUnmodifiableSystemObject()) {
			throw new ObjectFieldSystemException(
				"Priority cannot be set for object fields of unmodifiable " +
					"system object definitions");
		}

		if (ObjectFieldUtil.isMetadata(name)) {
			throw new ObjectFieldSystemException(
				"Priority cannot be set for metadata object fields");
		}

		int maxMetadataPriority = getMaxMetadataPriority(
			objectDefinition.getObjectDefinitionId(), objectFieldPersistence);

		if (priority <= maxMetadataPriority) {
			throw new ObjectFieldPriorityException(
				"Priority must be greater than " + maxMetadataPriority);
		}
	}

}