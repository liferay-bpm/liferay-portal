/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.digital.signature.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rubens Soares
 */
@RunWith(Arquillian.class)
public class CollectDigitalSignaturePortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_layout = LayoutTestUtil.addTypePortletLayout(_group);
	}

	@Test
	public void testRender() throws Exception {
		_testRenderWithBlankBackURL();
		_testRenderWithExternalBackURL();
		_testRenderWithRelativeBackURL();
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
			String backURL)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		String path = "/collect_digital_signature/view.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(_group.getCompanyId()), _group,
			_layout);

		themeDisplay.setURLHome("/" + RandomTestUtil.randomString());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter("backURL", backURL);
		mockLiferayPortletRenderRequest.setParameter(
			"fileEntryId", String.valueOf(_fileEntry.getFileEntryId()));

		return mockLiferayPortletRenderRequest;
	}

	private void _testRenderWithBlankBackURL() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(StringPool.BLANK);

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockLiferayPortletRenderRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		Assert.assertEquals(
			themeDisplay.getURLHome(),
			mockLiferayPortletRenderRequest.getAttribute(
				"DIGITAL_SIGNATURE_BACK_URL"));
	}

	private void _testRenderWithExternalBackURL() throws Exception {
		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setPortalURL("http://localhost");

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
				_getMockLiferayPortletRenderRequest("https://example.com");

			_portlet.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			ThemeDisplay themeDisplay =
				(ThemeDisplay)mockLiferayPortletRenderRequest.getAttribute(
					WebKeys.THEME_DISPLAY);

			Assert.assertEquals(
				themeDisplay.getURLHome(),
				mockLiferayPortletRenderRequest.getAttribute(
					"DIGITAL_SIGNATURE_BACK_URL"));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _testRenderWithRelativeBackURL() throws Exception {
		String backURL = "/" + RandomTestUtil.randomString();

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(backURL);

		_portlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertEquals(
			backURL,
			mockLiferayPortletRenderRequest.getAttribute(
				"DIGITAL_SIGNATURE_BACK_URL"));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	private FileEntry _fileEntry;

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@Inject(
		filter = "component.name=com.liferay.digital.signature.web.internal.portlet.CollectDigitalSignaturePortlet"
	)
	private Portlet _portlet;

}