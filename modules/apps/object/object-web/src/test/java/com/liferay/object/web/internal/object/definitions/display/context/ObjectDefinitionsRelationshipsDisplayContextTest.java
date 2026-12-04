/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.object.definitions.display.context;

import com.liferay.object.constants.ObjectWebKeys;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionService;
import com.liferay.object.service.ObjectFieldService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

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
public class ObjectDefinitionsRelationshipsDisplayContextTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_setUpPortalUtil();
	}

	@Test
	@TestInfo("LPD-117772")
	public void testGetEditObjectDefinitionPrioritiesURL() throws Exception {
		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					Mockito.anyLong(), Mockito.eq("LPD-110248"))
			).thenReturn(
				true
			);

			Assert.assertNull(_getEditObjectDefinitionPrioritiesURL(false));
			Assert.assertNotNull(_getEditObjectDefinitionPrioritiesURL(true));

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(
					Mockito.anyLong(), Mockito.eq("LPD-110248"))
			).thenReturn(
				false
			);

			Assert.assertNull(_getEditObjectDefinitionPrioritiesURL(false));
			Assert.assertNull(_getEditObjectDefinitionPrioritiesURL(true));
		}
	}

	private String _getEditObjectDefinitionPrioritiesURL(
			boolean updatePermission)
		throws Exception {

		ObjectDefinitionsRelationshipsDisplayContext
			objectDefinitionsRelationshipsDisplayContext =
				new ObjectDefinitionsRelationshipsDisplayContext(
					_getHttpServletRequest(),
					_getObjectDefinitionModelResourcePermission(
						updatePermission),
					Mockito.mock(ObjectDefinitionService.class),
					Mockito.mock(ObjectFieldService.class),
					Mockito.mock(ObjectFolderLocalService.class),
					Mockito.mock(SystemObjectDefinitionManagerRegistry.class));

		return objectDefinitionsRelationshipsDisplayContext.
			getEditObjectDefinitionPrioritiesURL();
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

	private ModelResourcePermission<ObjectDefinition>
			_getObjectDefinitionModelResourcePermission(
				boolean updatePermission)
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

		return objectDefinitionModelResourcePermission;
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