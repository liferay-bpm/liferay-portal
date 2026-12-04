/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {FrontendDataSetContext} from '@liferay/frontend-data-set-web';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import EditObjectDefinitionPrioritiesButton from '../../components/ObjectDefinitionPriorities/EditObjectDefinitionPrioritiesButton';

describe('EditObjectDefinitionPrioritiesButton', () => {
	it('opens the side panel of the data set', async () => {
		const openSidePanel = jest.fn();

		render(
			<FrontendDataSetContext.Provider value={{openSidePanel} as any}>
				<EditObjectDefinitionPrioritiesButton url="http://localhost/edit_object_definition_priorities" />
			</FrontendDataSetContext.Provider>
		);

		await userEvent.click(
			screen.getByRole('button', {name: 'arrange-order'})
		);

		expect(openSidePanel).toHaveBeenCalledWith({
			url: 'http://localhost/edit_object_definition_priorities',
		});
	});
});
