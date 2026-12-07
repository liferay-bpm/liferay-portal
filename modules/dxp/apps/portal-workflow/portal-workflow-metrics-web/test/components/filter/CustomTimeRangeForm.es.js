/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {cleanup, fireEvent, render, screen} from '@testing-library/react';
import React from 'react';

import CustomTimeRangeForm from '../../../src/main/resources/META-INF/resources/js/components/filter/CustomTimeRangeForm.es';
import {MockRouter} from '../../mock/MockRouter.es';

import '@testing-library/jest-dom';

const query =
	'?filters.dateEnd=2019-12-09&filters.dateStart=2019-12-03&filters.timeRange%5B0%5D=custom';

describe('The performance by assignee card component should', () => {
	let getAllByPlaceholderText;

	afterEach(cleanup);

	beforeEach(() => {
		const wrapper = ({children}) => (
			<MockRouter query={query}>{children}</MockRouter>
		);

		const renderResult = render(<CustomTimeRangeForm />, {
			wrapper,
		});

		getAllByPlaceholderText = renderResult.getAllByPlaceholderText;
	});

	test('Accept a start date in January 1970', () => {
		const [dateStartInput, dateEndInput] =
			getAllByPlaceholderText('MM/DD/YYYY');

		fireEvent.change(dateStartInput, {target: {value: '01/02/1970'}});
		fireEvent.blur(dateStartInput);

		fireEvent.change(dateEndInput, {target: {value: '06/22/2021'}});
		fireEvent.blur(dateEndInput);

		expect(
			screen.queryByText('the-date-cannot-be-earlier-than-1970')
		).not.toBeInTheDocument();
	});

	test('Be redered with default custom dates', () => {
		const dates = getAllByPlaceholderText('MM/DD/YYYY');

		expect(dates[0].value).toBe('12/03/2019');
		expect(dates[1].value).toBe('12/09/2019');
	});

	test('Show an error for a date after today', () => {
		const [, dateEndInput] = getAllByPlaceholderText('MM/DD/YYYY');

		fireEvent.change(dateEndInput, {
			target: {value: `01/01/${new Date().getFullYear() + 1}`},
		});
		fireEvent.blur(dateEndInput);

		expect(
			screen.getByText('please-enter-a-valid-date')
		).toBeInTheDocument();
	});

	test('Show an error for empty dates', () => {
		const [dateStartInput, dateEndInput] =
			getAllByPlaceholderText('MM/DD/YYYY');

		fireEvent.change(dateStartInput, {target: {value: ''}});
		fireEvent.blur(dateStartInput);

		fireEvent.change(dateEndInput, {target: {value: ''}});
		fireEvent.blur(dateEndInput);

		expect(screen.getAllByText('please-enter-a-valid-date')).toHaveLength(
			2
		);
	});
});
