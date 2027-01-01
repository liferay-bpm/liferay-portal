/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.internal.upgrade.v5_1_4.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge Avalos
 */
@RunWith(Arquillian.class)
public class PollsPortletIdToDDMPortletIdUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@After
	public void tearDown() throws Exception {
		_deleteResourceAction(_pollsDisplayResourceAction);
		_deleteResourceAction(_pollsResourceAction);

		CacheRegistryUtil.clear();

		_multiVMPool.clear();
	}

	@Test
	public void testUpgrade() throws Exception {
		Map<String, Long> formAdminBitwiseValues = _getBitwiseValues(
			DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN);
		Map<String, Long> formBitwiseValues = _getBitwiseValues(
			DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM);

		Assert.assertFalse(
			formAdminBitwiseValues.containsKey(ActionKeys.ADD_ENTRY));
		Assert.assertFalse(
			formBitwiseValues.containsKey(ActionKeys.ACCESS_IN_CONTROL_PANEL));

		_pollsDisplayResourceAction =
			_resourceActionLocalService.addResourceAction(
				"com_liferay_polls_web_portlet_PollsDisplayPortlet",
				ActionKeys.ACCESS_IN_CONTROL_PANEL,
				formBitwiseValues.get(ActionKeys.ADD_TO_PAGE));
		_pollsResourceAction = _resourceActionLocalService.addResourceAction(
			"com_liferay_polls_web_portlet_PollsPortlet", ActionKeys.ADD_ENTRY,
			formAdminBitwiseValues.get(ActionKeys.ACCESS_IN_CONTROL_PANEL));

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator, _CLASS_NAME);

		upgradeProcess.upgrade();

		_multiVMPool.clear();

		Assert.assertEquals(
			formAdminBitwiseValues,
			_getBitwiseValues(DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN));
		Assert.assertEquals(
			formBitwiseValues,
			_getBitwiseValues(DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM));
		Assert.assertEquals(
			Collections.emptyMap(),
			_getBitwiseValues(
				"com_liferay_polls_web_portlet_PollsDisplayPortlet"));
		Assert.assertEquals(
			Collections.emptyMap(),
			_getBitwiseValues("com_liferay_polls_web_portlet_PollsPortlet"));
	}

	private void _deleteResourceAction(ResourceAction resourceAction)
		throws Exception {

		if (resourceAction == null) {
			return;
		}

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			"delete from ResourceAction where resourceActionId = " +
				resourceAction.getResourceActionId());
	}

	private Map<String, Long> _getBitwiseValues(String name) {
		Map<String, Long> bitwiseValues = new HashMap<>();

		for (ResourceAction resourceAction :
				_resourceActionLocalService.getResourceActions(name)) {

			bitwiseValues.put(
				resourceAction.getActionId(), resourceAction.getBitwiseValue());
		}

		return bitwiseValues;
	}

	private static final String _CLASS_NAME =
		"com.liferay.dynamic.data.mapping.internal.upgrade.v5_1_4." +
			"PollsPortletIdToDDMPortletIdUpgradeProcess";

	@Inject
	private MultiVMPool _multiVMPool;

	private ResourceAction _pollsDisplayResourceAction;
	private ResourceAction _pollsResourceAction;

	@Inject
	private ResourceActionLocalService _resourceActionLocalService;

	@Inject(
		filter = "component.name=com.liferay.dynamic.data.mapping.internal.upgrade.registry.DDMServiceUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}