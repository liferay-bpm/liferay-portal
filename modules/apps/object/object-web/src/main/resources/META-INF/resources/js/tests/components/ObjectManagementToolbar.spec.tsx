/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import fetchMock from 'fetch-mock';
import React from 'react';

import '@testing-library/jest-dom';

import ObjectManagementToolbar from '../../components/ObjectManagementToolbar';

const baseProps = {
	allowStandaloneObjectEntry: false,
	backURL: '',
	hasPublishObjectPermission: true,
	hasUpdateObjectDefinitionPermission: true,
	isApproved: true,
	isRootDescendantNode: false,
	isRootNode: false,
	label: 'Thread',
	loading: false,
	objectDefinitionExternalReferenceCode: 'THREAD',
	objectDefinitionId: 1,
	onSubmit: () => {},
	portletNamespace: '_test_',
	screenNavigationCategoryKey: 'fields',
	system: false,
};

describe('ObjectManagementToolbar', () => {
	afterEach(() => {
		fetchMock.hardReset();

		Liferay.FeatureFlags['LPD-110248'] = false;
	});

	beforeEach(() => {
		Liferay.FeatureFlags['LPD-110248'] = true;
	});

	it('hides the arrange order button on the other tabs', () => {
		render(
			<ObjectManagementToolbar
				{...baseProps}
				screenNavigationCategoryKey="actions"
			/>
		);

		expect(
			screen.queryByRole('button', {name: 'arrange-order'})
		).toBeNull();
	});

	it('hides the arrange order button with the feature flag disabled', () => {
		Liferay.FeatureFlags['LPD-110248'] = false;

		render(<ObjectManagementToolbar {...baseProps} />);

		expect(
			screen.queryByRole('button', {name: 'arrange-order'})
		).toBeNull();
	});

	it('hides the arrange order button without the permission to update the object definition', () => {
		render(
			<ObjectManagementToolbar
				{...baseProps}
				hasUpdateObjectDefinitionPermission={false}
			/>
		);

		expect(
			screen.queryByRole('button', {name: 'arrange-order'})
		).toBeNull();
	});

	it('opens the arrange order modal from the fields tab', async () => {
		fetchMock.mockGlobal();

		fetchMock.get('/o/object-admin/v1.0/object-definitions/1', {
			defaultLanguageId: 'en_US',
			label: {en_US: 'Thread'},
			name: 'Thread',
			objectFields: [],
			objectRelationships: [],
		});

		render(<ObjectManagementToolbar {...baseProps} />);

		await userEvent.click(
			screen.getByRole('button', {name: 'arrange-order'})
		);

		expect(
			await screen.findByRole('dialog', {
				name: 'arrange-fields-and-relationships',
			})
		).toBeInTheDocument();
	});

	it('shows the arrange order button on the relationships tab', () => {
		render(
			<ObjectManagementToolbar
				{...baseProps}
				screenNavigationCategoryKey="relationships"
			/>
		);

		expect(
			screen.getByRole('button', {name: 'arrange-order'})
		).toBeInTheDocument();
	});
});
