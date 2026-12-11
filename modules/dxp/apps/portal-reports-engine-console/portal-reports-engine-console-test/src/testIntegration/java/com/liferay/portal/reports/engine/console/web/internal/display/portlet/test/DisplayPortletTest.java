/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.reports.engine.console.web.internal.display.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.LiferayPortletContext;
import com.liferay.portal.kernel.portlet.PortletContainerUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.permission.ModelPermissionsFactory;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.ServletContextPool;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.reports.engine.console.constants.ReportsEngineConsolePortletKeys;
import com.liferay.portal.reports.engine.console.model.Definition;
import com.liferay.portal.reports.engine.console.model.Entry;
import com.liferay.portal.reports.engine.console.model.Source;
import com.liferay.portal.reports.engine.console.service.DefinitionLocalService;
import com.liferay.portal.reports.engine.console.service.EntryLocalService;
import com.liferay.portal.reports.engine.console.service.SourceLocalService;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;
import com.liferay.portlet.test.MockPortletRequestDispatcher;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletRequestDispatcher;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DisplayPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-116078")
	public void testRender() throws Exception {
		_group = GroupTestUtil.addGroup();

		Source source = _sourceLocalService.addSource(
			TestPropsValues.getUserId(), _group.getGroupId(),
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			"org.hsqldb.jdbc.JDBCDriver",
			"jdbc:hsqldb:mem:" + RandomTestUtil.randomString() +
				";shutdown=true",
			RandomTestUtil.randomString(), StringPool.BLANK,
			_getServiceContext(Source.class.getName()));

		Definition definition = _definitionLocalService.addDefinition(
			TestPropsValues.getUserId(), _group.getGroupId(),
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			null, source.getSourceId(), StringPool.BLANK,
			RandomTestUtil.randomString(),
			new UnsyncByteArrayInputStream(RandomTestUtil.randomBytes()),
			_getServiceContext(Definition.class.getName()));

		MockLiferayPortletRenderRequest
			definitionMockLiferayPortletRenderRequest =
				_getMockLiferayPortletRenderRequest();

		definitionMockLiferayPortletRenderRequest.setParameter(
			"definitionId", String.valueOf(definition.getDefinitionId()));

		MockLiferayPortletRenderRequest sourceMockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		sourceMockLiferayPortletRenderRequest.setParameter(
			"sourceId", String.valueOf(source.getSourceId()));

		_user = UserTestUtil.addUser();

		UserTestUtil.setUser(_user);

		_portlet.render(
			definitionMockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());
		_portlet.render(
			sourceMockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertNull(
			definitionMockLiferayPortletRenderRequest.getAttribute(
				"DEFINITION"));
		Assert.assertTrue(
			SessionErrors.contains(
				definitionMockLiferayPortletRenderRequest,
				PrincipalException.MustHavePermission.class));
		Assert.assertNull(
			sourceMockLiferayPortletRenderRequest.getAttribute("SOURCE"));
		Assert.assertTrue(
			SessionErrors.contains(
				sourceMockLiferayPortletRenderRequest,
				PrincipalException.MustHavePermission.class));

		_testRenderWithMVCPath();

		Entry entry = _entryLocalService.createEntry(
			RandomTestUtil.randomLong());

		entry.setGroupId(_group.getGroupId());
		entry.setCompanyId(_group.getCompanyId());
		entry.setUserId(TestPropsValues.getUserId());
		entry.setUserName(RandomTestUtil.randomString());
		entry.setDefinitionId(definition.getDefinitionId());

		entry = _entryLocalService.addEntry(entry);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, ReportsEngineConsolePortletKeys.DISPLAY_REPORTS);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"portal_web.docroot.html.portal.render_portlet_jsp",
				LoggerTestUtil.ERROR)) {

			String content = _getContent(entry.getEntryId(), layout);

			Assert.assertFalse(content.contains(entry.getUserName()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		_setViewPermission(Entry.class.getName(), entry.getEntryId());

		String content = _getContent(entry.getEntryId(), layout);

		Assert.assertFalse(content.contains(definition.getName(LocaleUtil.US)));
		Assert.assertTrue(content.contains(entry.getUserName()));
		Assert.assertFalse(content.contains(source.getName(LocaleUtil.US)));

		_setViewPermission(
			Definition.class.getName(), definition.getDefinitionId());

		content = _getContent(entry.getEntryId(), layout);

		Assert.assertTrue(content.contains(definition.getName(LocaleUtil.US)));
		Assert.assertFalse(content.contains(source.getName(LocaleUtil.US)));

		_setViewPermission(Source.class.getName(), source.getSourceId());

		content = _getContent(entry.getEntryId(), layout);

		Assert.assertTrue(content.contains(source.getName(LocaleUtil.US)));

		_entryLocalService.deleteEntry(entry);
	}

	private String _getContent(long entryId, Layout layout) throws Exception {
		ServletContext servletContext = ServletContextPool.get(
			StringPool.BLANK);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				servletContext, HttpMethods.GET, StringPool.BLANK) {

				@Override
				public RequestDispatcher getRequestDispatcher(String path) {
					return servletContext.getRequestDispatcher(path);
				}

			};

		mockHttpServletRequest.setAttribute(WebKeys.CTX, servletContext);
		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL, StringPool.SLASH);
		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(_group.getCompanyId()), _group,
			layout);

		themeDisplay.setLifecycleRender(true);
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setUser(_user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		String portletNamespace = _portal.getPortletNamespace(
			ReportsEngineConsolePortletKeys.DISPLAY_REPORTS);

		mockHttpServletRequest.setParameter(
			portletNamespace + "entryId", String.valueOf(entryId));
		mockHttpServletRequest.setParameter(
			portletNamespace + "mvcPath",
			"/admin/report/requested_report_detail.jsp");

		mockHttpServletRequest.setParameter(
			"p_p_id", ReportsEngineConsolePortletKeys.DISPLAY_REPORTS);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		PortletContainerUtil.render(
			mockHttpServletRequest, mockHttpServletResponse,
			_portletLocalService.getPortletById(
				_group.getCompanyId(),
				ReportsEngineConsolePortletKeys.DISPLAY_REPORTS));

		return mockHttpServletResponse.getContentAsString();
	}

	private MockLiferayPortletRenderRequest
		_getMockLiferayPortletRenderRequest() {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/display/reports_display.jsp",
			_liferayPortletContext);

		return mockLiferayPortletRenderRequest;
	}

	private ServiceContext _getServiceContext(String className)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				new String[] {ActionKeys.VIEW}, null, className));

		return serviceContext;
	}

	private String _render(String mvcPath) throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + mvcPath,
			_liferayPortletContext);
		mockLiferayPortletRenderRequest.setParameter("mvcPath", mvcPath);

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return _path;
	}

	private void _setViewPermission(String name, long primKey)
		throws Exception {

		Role role = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), name, ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(primKey), role.getRoleId(),
			new String[] {ActionKeys.VIEW});
	}

	private void _testRenderWithMVCPath() throws Exception {
		Assert.assertEquals(
			"/display/reports_display.jsp",
			_render("/admin/data_source/edit_data_source.jsp"));
		Assert.assertEquals(
			"/admin/report/deliver_report.jsp",
			_render("/admin/report/deliver_report.jsp"));
		Assert.assertEquals(
			"/admin/report/requested_report_detail.jsp",
			_render("/admin/report/requested_report_detail.jsp"));
		Assert.assertEquals("/admin/view.jsp", _render("/admin/view.jsp"));
		Assert.assertEquals(
			"/display/reports_display.jsp",
			_render("/display/reports_display.jsp"));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DefinitionLocalService _definitionLocalService;

	@Inject
	private EntryLocalService _entryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private final LiferayPortletContext _liferayPortletContext =
		new MockLiferayPortletContext(null) {

			@Override
			public PortletRequestDispatcher getRequestDispatcher(String path) {
				_path = path;

				return new MockPortletRequestDispatcher();
			}

		};

	private String _path;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "jakarta.portlet.name=" + ReportsEngineConsolePortletKeys.DISPLAY_REPORTS
	)
	private Portlet _portlet;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SourceLocalService _sourceLocalService;

	@DeleteAfterTestRun
	private User _user;

}