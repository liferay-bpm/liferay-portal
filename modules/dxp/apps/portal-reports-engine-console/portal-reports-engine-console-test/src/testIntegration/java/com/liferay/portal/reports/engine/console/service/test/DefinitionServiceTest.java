/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.reports.engine.console.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.permission.ModelPermissionsFactory;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.reports.engine.console.model.Definition;
import com.liferay.portal.reports.engine.console.service.DefinitionLocalServiceUtil;
import com.liferay.portal.reports.engine.console.service.DefinitionServiceUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.InputStream;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Inácio Nery
 */
@RunWith(Arquillian.class)
public class DefinitionServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		setUpDefinition();
		setUpPermissionChecker();
	}

	@After
	public void tearDown() throws PortalException {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
	}

	@Test
	public void testGetDefinitionsAsAdminUser() throws Exception {
		List<Definition> definitions = getDefinitions(
			_adminPermissionChecker, QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(definitions.toString(), 10, definitions.size());
	}

	@Test
	public void testGetDefinitionsAsGuestUser() throws Exception {
		List<Definition> definitions = getDefinitions(
			_guestPermissionChecker, QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(definitions.toString(), 5, definitions.size());
	}

	@Test
	public void testGetDefinitionsCountAsAdminUser() throws Exception {
		Assert.assertEquals(10, getDefinitionsCount(_adminPermissionChecker));
	}

	@Test
	public void testGetDefinitionsCountAsGuestUser() throws Exception {
		Assert.assertEquals(5, getDefinitionsCount(_guestPermissionChecker));
	}

	@Test
	public void testGetDefinitionsLimitedAsAdminUser() throws Exception {
		List<Definition> definitions = getDefinitions(
			_adminPermissionChecker, 0, 5);

		Assert.assertEquals(definitions.toString(), 5, definitions.size());
	}

	@Test
	public void testGetDefinitionsLimitedAsGuestUser() throws Exception {
		List<Definition> definitions = getDefinitions(
			_guestPermissionChecker, 0, 5);

		Assert.assertEquals(definitions.toString(), 5, definitions.size());
	}

	@Test
	public void testUpdateDefinition() throws Exception {
		User user = UserTestUtil.addUser();

		UserLocalServiceUtil.addGroupUser(_group.getGroupId(), user);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				new String[] {"UPDATE", "VIEW"}, null,
				Definition.class.getName()));

		Definition definition;

		try (InputStream inputStream =
				DefinitionServiceTest.class.getResourceAsStream(
					"dependencies/" + _TEMPLATE_NAME + ".jrxml")) {

			definition = DefinitionLocalServiceUtil.addDefinition(
				TestPropsValues.getUserId(), _group.getGroupId(),
				HashMapBuilder.put(
					LocaleUtil.US, RandomTestUtil.randomString()
				).build(),
				null, 0, null, _TEMPLATE_NAME + ".jrxml", inputStream,
				serviceContext);
		}

		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ServiceContext updateServiceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			DefinitionServiceUtil.updateDefinition(
				definition.getDefinitionId(), nameMap, null, 0, null, null,
				null, updateServiceContext);

			Role role = RoleLocalServiceUtil.getRole(
				TestPropsValues.getCompanyId(), RoleConstants.SITE_MEMBER);

			Assert.assertTrue(
				ResourcePermissionLocalServiceUtil.hasResourcePermission(
					definition.getCompanyId(), Definition.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(definition.getDefinitionId()),
					role.getRoleId(), "UPDATE"));

			updateServiceContext.setModelPermissions(
				ModelPermissionsFactory.create(
					_DEFINITION_GROUP_PERMISSIONS, null,
					Definition.class.getName()));

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> DefinitionServiceUtil.updateDefinition(
						definition.getDefinitionId(), nameMap, null, 0, null,
						null, null, updateServiceContext));

			Assert.assertArrayEquals(
				new String[] {"PERMISSIONS"}, mustHavePermission.actionId);
		}

		UserLocalServiceUtil.deleteUser(user);
	}

	protected List<Definition> getDefinitions(
			PermissionChecker permissionChecker, int start, int end)
		throws Exception {

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		return DefinitionServiceUtil.getDefinitions(
			_group.getGroupId(), null, null, null, _TEMPLATE_NAME, false, start,
			end, null);
	}

	protected int getDefinitionsCount(PermissionChecker permissionChecker)
		throws Exception {

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		return DefinitionServiceUtil.getDefinitionsCount(
			_group.getGroupId(), null, null, null, _TEMPLATE_NAME, false);
	}

	protected User getUser(String roleName) throws Exception {
		Role role = RoleLocalServiceUtil.getRole(
			TestPropsValues.getCompanyId(), roleName);

		List<User> users = UserLocalServiceUtil.getRoleUsers(
			role.getRoleId(), 0, 1);

		return users.get(0);
	}

	protected void setUpDefinition() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				_DEFINITION_GROUP_PERMISSIONS, null,
				Definition.class.getName()));

		for (int i = 0; i < 5; i++) {
			Map<Locale, String> nameMap = HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build();

			try (InputStream inputStream =
					DefinitionServiceTest.class.getResourceAsStream(
						"dependencies/" + _TEMPLATE_NAME + ".jrxml")) {

				DefinitionLocalServiceUtil.addDefinition(
					TestPropsValues.getUserId(), _group.getGroupId(), nameMap,
					null, 0, null, _TEMPLATE_NAME + ".jrxml", inputStream,
					serviceContext);
			}
		}

		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				_DEFINITION_GROUP_PERMISSIONS, new String[] {"VIEW"},
				Definition.class.getName()));

		for (int i = 0; i < 5; i++) {
			Map<Locale, String> nameMap = HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build();

			try (InputStream inputStream =
					DefinitionServiceTest.class.getResourceAsStream(
						"dependencies/" + _TEMPLATE_NAME + ".jrxml")) {

				DefinitionLocalServiceUtil.addDefinition(
					TestPropsValues.getUserId(), _group.getGroupId(), nameMap,
					null, 0, null, _TEMPLATE_NAME + ".jrxml", inputStream,
					serviceContext);
			}
		}
	}

	protected void setUpPermissionChecker() throws Exception {
		User adminUser = getUser(RoleConstants.ADMINISTRATOR);

		_adminPermissionChecker = PermissionCheckerFactoryUtil.create(
			adminUser);

		User guestUser = getUser(RoleConstants.GUEST);

		_guestPermissionChecker = PermissionCheckerFactoryUtil.create(
			guestUser);
	}

	private static final String[] _DEFINITION_GROUP_PERMISSIONS = {
		"ADD_REPORT", "DELETE", "PERMISSIONS", "UPDATE", "VIEW"
	};

	private static final String _TEMPLATE_NAME =
		"reports_admin_template_source_sample_list_type";

	private PermissionChecker _adminPermissionChecker;

	@DeleteAfterTestRun
	private Group _group;

	private PermissionChecker _guestPermissionChecker;
	private PermissionChecker _originalPermissionChecker;

}