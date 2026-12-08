/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.TimeZoneUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.constants.WorkflowPortletKeys;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;
import jakarta.portlet.PortletRequest;
import jakarta.portlet.ResourceServingPortlet;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class ControlPanelWorkflowInstancePortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_user = UserTestUtil.addUser();
	}

	@Test
	@TestInfo("LPD-119802")
	public void testProcessAction() throws Exception {
		Assert.assertTrue(
			SessionErrors.isEmpty(_processAction(TestPropsValues.getUser())));

		_assertMustHavePermission(
			SessionErrors.get(
				_processAction(_user),
				PrincipalException.MustHavePermission.class));

		_addRoleUser();

		Assert.assertTrue(SessionErrors.isEmpty(_processAction(_user)));
	}

	@Test
	@TestInfo("LPD-119802")
	public void testRender() throws Exception {
		_render(TestPropsValues.getUser());

		_assertPrincipalException(() -> _render(_user));

		_addRoleUser();

		_render(_user);
	}

	@Test
	@TestInfo("LPD-119802")
	public void testServeResource() throws Exception {
		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		_setThemeDisplay(mockLiferayResourceRequest, _user);

		ResourceServingPortlet resourceServingPortlet =
			(ResourceServingPortlet)_portlet;

		_assertPrincipalException(
			() -> resourceServingPortlet.serveResource(
				mockLiferayResourceRequest, new MockLiferayResourceResponse()));
	}

	private void _addRoleUser() throws Exception {
		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			_role, WorkflowPortletKeys.CONTROL_PANEL_WORKFLOW_INSTANCE,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ActionKeys.ACCESS_IN_CONTROL_PANEL);

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	private void _assertMustHavePermission(Object object) {
		PrincipalException.MustHavePermission mustHavePermission =
			(PrincipalException.MustHavePermission)object;

		Assert.assertArrayEquals(
			new String[] {ActionKeys.ACCESS_IN_CONTROL_PANEL},
			mustHavePermission.actionId);
	}

	private void _assertPrincipalException(
		UnsafeRunnable<Exception> unsafeRunnable) {

		PortletException portletException = Assert.assertThrows(
			PortletException.class, unsafeRunnable::run);

		_assertMustHavePermission(portletException.getCause());
	}

	private MockLiferayPortletActionRequest _processAction(User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		_setThemeDisplay(mockLiferayPortletActionRequest, user);

		_portlet.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		return mockLiferayPortletActionRequest;
	}

	private void _render(User user) throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/view.jsp",
			new MockLiferayPortletContext("/view.jsp"));

		_setThemeDisplay(mockLiferayPortletRenderRequest, user);

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());
	}

	private void _setThemeDisplay(PortletRequest portletRequest, User user)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(user.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			_permissionCheckerFactory.create(user));

		Group group = _groupLocalService.getGroup(
			user.getCompanyId(), GroupConstants.GUEST);

		themeDisplay.setScopeGroupId(group.getGroupId());

		themeDisplay.setTimeZone(TimeZoneUtil.getDefault());
		themeDisplay.setUser(user);

		portletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Inject(
		filter = "jakarta.portlet.name=" + WorkflowPortletKeys.CONTROL_PANEL_WORKFLOW_INSTANCE
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}