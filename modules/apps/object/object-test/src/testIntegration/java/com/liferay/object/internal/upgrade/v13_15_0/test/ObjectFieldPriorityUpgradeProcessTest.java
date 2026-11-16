/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_15_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.internal.upgrade.test.BasePriorityUpgradeProcessTestCase;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.runner.RunWith;

/**
 * @author Mario Gomes
 */
@RunWith(Arquillian.class)
public class ObjectFieldPriorityUpgradeProcessTest
	extends BasePriorityUpgradeProcessTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Override
	protected void assertPriority(
			ObjectField objectField, ObjectRelationship objectRelationship)
		throws Exception {

		Assert.assertEquals(
			objectRelationship.getPriority() + 1000, objectField.getPriority());

		objectField = objectFieldLocalService.getObjectField(
			objectField.getObjectDefinitionId(), "status");

		Assert.assertEquals(9000, objectField.getPriority());

		objectField = objectFieldLocalService.getObjectField(
			objectRelationship.getObjectFieldId2());

		int objectFieldsCount = objectFieldLocalService.getObjectFieldsCount(
			objectField.getObjectDefinitionId());

		Assert.assertEquals(
			objectFieldsCount * 1000, objectField.getPriority());
	}

	@Override
	protected String getTableName() {
		return "ObjectField";
	}

	@Override
	protected String getUpgradeStepClassName() {
		return "com.liferay.object.internal.upgrade.v13_15_0." +
			"ObjectFieldPriorityUpgradeProcess";
	}

}