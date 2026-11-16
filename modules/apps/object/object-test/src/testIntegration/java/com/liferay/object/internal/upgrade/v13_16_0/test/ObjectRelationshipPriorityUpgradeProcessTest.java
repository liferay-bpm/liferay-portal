/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_16_0.test;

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
public class ObjectRelationshipPriorityUpgradeProcessTest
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
			objectField.getPriority() - 1000, objectRelationship.getPriority());
	}

	@Override
	protected String getTableName() {
		return "ObjectRelationship";
	}

	@Override
	protected String getUpgradeStepClassName() {
		return "com.liferay.object.internal.upgrade.v13_16_0." +
			"ObjectRelationshipPriorityUpgradeProcess";
	}

}