/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.lists.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.lists.constants.DDLActionKeys;
import com.liferay.dynamic.data.lists.constants.DDLRecordConstants;
import com.liferay.dynamic.data.lists.helper.DDLRecordSetTestHelper;
import com.liferay.dynamic.data.lists.helper.DDLRecordTestHelper;
import com.liferay.dynamic.data.lists.model.DDLRecord;
import com.liferay.dynamic.data.lists.model.DDLRecordSet;
import com.liferay.dynamic.data.lists.model.DDLRecordVersion;
import com.liferay.dynamic.data.lists.service.DDLRecordVersionService;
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
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DDLRecordVersionServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetRecordVersion() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDLRecordSetTestHelper recordSetTestHelper = new DDLRecordSetTestHelper(
			group);

		DDLRecordSet recordSet = recordSetTestHelper.addRecordSet(
			DDMFormTestUtil.createDDMForm(RandomTestUtil.randomString()));

		DDLRecordTestHelper recordTestHelper = new DDLRecordTestHelper(
			group, recordSet);

		DDLRecord record = recordTestHelper.addRecord();

		DDLRecordVersion approvedRecordVersion = record.getRecordVersion();

		Assert.assertTrue(approvedRecordVersion.isApproved());

		recordTestHelper.updateRecord(
			record.getRecordId(), false,
			DDLRecordConstants.DISPLAY_INDEX_DEFAULT, record.getDDMFormValues(),
			WorkflowConstants.ACTION_SAVE_DRAFT);

		DDLRecordVersion draftRecordVersion = record.getLatestRecordVersion();

		Assert.assertTrue(draftRecordVersion.isDraft());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_setResourcePermissions(recordSet, role, ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_assertRecordVersion(approvedRecordVersion);

			_assertMustHavePermission(
				() -> _ddlRecordVersionService.getRecordVersion(
					draftRecordVersion.getRecordId(),
					draftRecordVersion.getVersion()));
			_assertMustHavePermission(
				() -> _ddlRecordVersionService.getRecordVersion(
					draftRecordVersion.getRecordVersionId()));
		}

		_assertRecordVersion(
			ActionKeys.UPDATE, recordSet, draftRecordVersion, role, user);
		_assertRecordVersion(
			DDLActionKeys.ADD_RECORD, recordSet, draftRecordVersion, role,
			user);

		_groupLocalService.deleteGroup(group);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _assertMustHavePermission(ThrowingRunnable throwingRunnable) {
		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
	}

	private void _assertRecordVersion(DDLRecordVersion recordVersion)
		throws Exception {

		Assert.assertEquals(
			recordVersion,
			_ddlRecordVersionService.getRecordVersion(
				recordVersion.getRecordId(), recordVersion.getVersion()));
		Assert.assertEquals(
			recordVersion,
			_ddlRecordVersionService.getRecordVersion(
				recordVersion.getRecordVersionId()));
	}

	private void _assertRecordVersion(
			String actionId, DDLRecordSet recordSet,
			DDLRecordVersion recordVersion, Role role, User user)
		throws Exception {

		_setResourcePermissions(recordSet, role, actionId, ActionKeys.VIEW);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_assertRecordVersion(recordVersion);
		}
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

	@Inject
	private DDLRecordVersionService _ddlRecordVersionService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}