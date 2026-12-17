/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.lists.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.lists.constants.DDLPortletKeys;
import com.liferay.dynamic.data.lists.constants.DDLRecordConstants;
import com.liferay.dynamic.data.lists.constants.DDLWebKeys;
import com.liferay.dynamic.data.lists.helper.DDLRecordSetTestHelper;
import com.liferay.dynamic.data.lists.helper.DDLRecordTestHelper;
import com.liferay.dynamic.data.lists.model.DDLRecord;
import com.liferay.dynamic.data.lists.model.DDLRecordSet;
import com.liferay.dynamic.data.lists.model.DDLRecordVersion;
import com.liferay.dynamic.data.mapping.test.util.DDMFormTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.RenderRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DDLDisplayPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testSetDDLRecordRequestAttribute() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDLRecordSetTestHelper recordSetTestHelper = new DDLRecordSetTestHelper(
			group);

		DDLRecordSet recordSet = recordSetTestHelper.addRecordSet(
			DDMFormTestUtil.createDDMForm(RandomTestUtil.randomString()));

		DDLRecordTestHelper recordTestHelper = new DDLRecordTestHelper(
			group, recordSet);

		DDLRecord record = recordTestHelper.addRecord();

		DDLRecordVersion approvedRecordVersion = record.getRecordVersion();

		recordTestHelper.updateRecord(
			record.getRecordId(), false,
			DDLRecordConstants.DISPLAY_INDEX_DEFAULT, record.getDDMFormValues(),
			WorkflowConstants.ACTION_SAVE_DRAFT);

		DDLRecordVersion draftRecordVersion = record.getLatestRecordVersion();

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_setResourcePermissions(recordSet, role, ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_assertViewRecordVersions(
				approvedRecordVersion, draftRecordVersion, _ddlDisplayPortlet);
			_assertViewRecordVersions(
				approvedRecordVersion, draftRecordVersion, _ddlPortlet);
		}

		_setResourcePermissions(
			recordSet, role, ActionKeys.UPDATE, ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_assertEditRecordVersions(draftRecordVersion, _ddlDisplayPortlet);
			_assertEditRecordVersions(draftRecordVersion, _ddlPortlet);
		}

		_groupLocalService.deleteGroup(group);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _assertEditRecordVersions(
			DDLRecordVersion draftRecordVersion, Portlet portlet)
		throws Exception {

		Assert.assertEquals(
			draftRecordVersion,
			_getRecordVersion("/edit_record.jsp", portlet, draftRecordVersion));
		Assert.assertEquals(
			draftRecordVersion,
			_getRecordVersion("/view_record.jsp", portlet, draftRecordVersion));
	}

	private void _assertMustHavePermission(
		String mvcPath, Portlet portlet, DDLRecordVersion recordVersion) {

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _getRecordVersion(mvcPath, portlet, recordVersion));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
	}

	private void _assertViewRecordVersions(
			DDLRecordVersion approvedRecordVersion,
			DDLRecordVersion draftRecordVersion, Portlet portlet)
		throws Exception {

		Assert.assertEquals(
			approvedRecordVersion,
			_getRecordVersion(
				"/view_record.jsp", portlet, approvedRecordVersion));

		_assertMustHavePermission(
			"/edit_record.jsp", portlet, draftRecordVersion);
		_assertMustHavePermission(
			"/view_record.jsp", portlet, draftRecordVersion);
	}

	private DDLRecordVersion _getRecordVersion(
			String mvcPath, Portlet portlet, DDLRecordVersion recordVersion)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter("mvcPath", mvcPath);
		mockLiferayPortletRenderRequest.setParameter(
			"recordId", String.valueOf(recordVersion.getRecordId()));
		mockLiferayPortletRenderRequest.setParameter(
			"version", recordVersion.getVersion());

		ReflectionTestUtil.invoke(
			portlet, "setDDLRecordRequestAttribute",
			new Class<?>[] {RenderRequest.class},
			mockLiferayPortletRenderRequest);

		return (DDLRecordVersion)mockLiferayPortletRenderRequest.getAttribute(
			DDLWebKeys.DYNAMIC_DATA_LISTS_RECORD_VERSION);
	}

	private void _setResourcePermissions(
			DDLRecordSet recordSet, Role role, String... actionIds)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), DDLRecordSet.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(recordSet.getRecordSetId()), role.getRoleId(),
			actionIds);
	}

	@Inject(
		filter = "jakarta.portlet.name=" + DDLPortletKeys.DYNAMIC_DATA_LISTS_DISPLAY
	)
	private Portlet _ddlDisplayPortlet;

	@Inject(
		filter = "jakarta.portlet.name=" + DDLPortletKeys.DYNAMIC_DATA_LISTS
	)
	private Portlet _ddlPortlet;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}