/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.object.definitions.display.context;

import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.list.type.service.ListTypeDefinitionService;
import com.liferay.object.constants.ObjectWebKeys;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Igor Franca
 */
public class ObjectDefinitionsFieldsDisplayContextTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_setUpLanguageUtil();
		_setUpPortalUtil();
	}

	@Test
	@TestInfo("LPD-117772")
	public void testGetCreationMenu() throws Exception {
		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class)) {

			Assert.assertTrue(ListUtil.isEmpty(_getTargets(false)));
			Assert.assertEquals(Arrays.asList("event"), _getTargets(true));

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					Mockito.anyLong(), Mockito.eq("LPD-110248"))
			).thenReturn(
				true
			);

			Assert.assertTrue(ListUtil.isEmpty(_getTargets(false)));
			Assert.assertEquals(
				Arrays.asList("event", "sidePanel"), _getTargets(true));
		}
	}

	private HttpServletRequest _getHttpServletRequest() {
		HttpServletRequest httpServletRequest = new MockHttpServletRequest();

		httpServletRequest.setAttribute(
			ObjectWebKeys.OBJECT_DEFINITION,
			Mockito.mock(ObjectDefinition.class));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setPermissionChecker(
			Mockito.mock(PermissionChecker.class));

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		return httpServletRequest;
	}

	private List<String> _getTargets(boolean updatePermission)
		throws Exception {

		ModelResourcePermission<ObjectDefinition>
			objectDefinitionModelResourcePermission = Mockito.mock(
				ModelResourcePermission.class);

		Mockito.when(
			objectDefinitionModelResourcePermission.contains(
				Mockito.any(PermissionChecker.class), Mockito.anyLong(),
				Mockito.eq(ActionKeys.UPDATE))
		).thenReturn(
			updatePermission
		);

		ObjectDefinitionsFieldsDisplayContext
			objectDefinitionsFieldsDisplayContext =
				new ObjectDefinitionsFieldsDisplayContext(
					Mockito.mock(DepotEntryLocalService.class),
					_getHttpServletRequest(),
					Mockito.mock(ListTypeDefinitionService.class),
					objectDefinitionModelResourcePermission,
					Mockito.mock(ObjectFieldBusinessTypeRegistry.class),
					Mockito.mock(ObjectFolderLocalService.class));

		CreationMenu creationMenu =
			objectDefinitionsFieldsDisplayContext.getCreationMenu();

		return TransformUtil.transform(
			(List<DropdownItem>)creationMenu.get("primaryItems"),
			dropdownItem -> (String)dropdownItem.get("target"));
	}

	private void _setUpLanguageUtil() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));
	}

	private void _setUpPortalUtil() {
		PortalUtil portalUtil = new PortalUtil();

		Portal portal = Mockito.mock(Portal.class);

		LiferayPortletResponse liferayPortletResponse = Mockito.mock(
			LiferayPortletResponse.class);

		Mockito.when(
			liferayPortletResponse.createRenderURL()
		).thenReturn(
			Mockito.mock(LiferayPortletURL.class)
		);

		Mockito.when(
			portal.getLiferayPortletResponse(Mockito.any())
		).thenReturn(
			liferayPortletResponse
		);

		portalUtil.setPortal(portal);
	}

}
