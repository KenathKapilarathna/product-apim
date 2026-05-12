/*
 * Copyright (c) 2024, WSO2 LLC. (http://www.wso2.org) All Rights Reserved.
 *
 * WSO2 LLC. licenses this file to you under the Apache License,
 * Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import Utils from "@support/utils";

describe("Backend Throughput Throttling Validation", () => {
    const publisher = 'publisher';
    const password = 'test123';
    const carbonUsername = 'admin';
    const carbonPassword = 'admin';
    const apiName = 'BackendThrottleTestAPI' + Math.floor(Date.now() / 1000);
    const apiVersion = '1.0.0';
    const apiContext = '/backend-throttle-' + Math.floor(Date.now() / 1000);

    before(function () {
        // Create a publisher user
        cy.carbonLogin(carbonUsername, carbonPassword);
        cy.addNewUser(publisher, ['Internal/publisher', 'Internal/creator', 'Internal/everyone'], password);
        cy.loginToPublisher(publisher, password);
    });

    it("1. Should show validation error when backend TPS fields are empty under Specify mode", () => {
        // Step 1: Create a new REST API
        cy.visit(`/publisher/apis`);
        cy.get('[data-testid="itest-rest-api-create-button"]', { timeout: 30000 }).click();
        cy.get('[data-testid="itest-id-apiname-input"]').type(apiName);
        cy.get('[data-testid="itest-id-apiversion-input"]').type(apiVersion);
        cy.get('[data-testid="itest-id-apicontext-input"]').type(apiContext);
        cy.get('[data-testid="itest-id-apiendpoint-input"]').type('https://petstore.swagger.io/v2');
        cy.get('[data-testid="itest-create-api-button"]').click();

        // Step 2: Navigate to Runtime Configuration
        cy.get('[data-testid="itest-api-details-runtime-config-link"]', { timeout: 30000 }).click();

        // Step 3: Select "Specify" for Maximum Backend Throughput
        cy.get('[data-testid="itest-throttling-specify-radio"]', { timeout: 20000 }).click();

        // Step 4: Clear TPS fields and leave them empty
        cy.get('[data-testid="itest-production-tps-input"]').clear();
        cy.get('[data-testid="itest-sandbox-tps-input"]').clear();

        // Step 5: Try to save
        cy.get('[data-testid="itest-api-runtime-save-button"]').click();

        // Step 6: Assert validation error messages appear
        cy.get('[data-testid="itest-production-tps-error"]', { timeout: 10000 })
            .should('be.visible')
            .and('contain', 'required');

        cy.get('[data-testid="itest-sandbox-tps-error"]', { timeout: 10000 })
            .should('be.visible')
            .and('contain', 'required');
    });

    it("2. Should successfully save when valid TPS values are entered", () => {
        // Step 1: Navigate to Runtime config
        cy.visit(`/publisher/apis`);
        cy.get(`[data-testid="itest-api-list-item-${apiName}"]`, { timeout: 30000 }).click();
        cy.get('[data-testid="itest-api-details-runtime-config-link"]').click();

        // Step 2: Select Specify and enter valid TPS values
        cy.get('[data-testid="itest-throttling-specify-radio"]', { timeout: 20000 }).click();
        cy.get('[data-testid="itest-production-tps-input"]').clear().type('100');
        cy.get('[data-testid="itest-sandbox-tps-input"]').clear().type('50');

        // Step 3: Save
        cy.get('[data-testid="itest-api-runtime-save-button"]').click();

        // Step 4: Assert success message
        cy.get('[data-testid="itest-api-saved-message"]', { timeout: 10000 })
            .should('be.visible');

        // Step 5: Reload and verify values persisted
        cy.reload();
        cy.get('[data-testid="itest-production-tps-input"]', { timeout: 20000 })
            .should('have.value', '100');
        cy.get('[data-testid="itest-sandbox-tps-input"]')
            .should('have.value', '50');
    });

    it("3. Should switch back to Unlimited and clear TPS values", () => {
        // Step 1: Navigate to Runtime config
        cy.visit(`/publisher/apis`);
        cy.get(`[data-testid="itest-api-list-item-${apiName}"]`, { timeout: 30000 }).click();
        cy.get('[data-testid="itest-api-details-runtime-config-link"]').click();

        // Step 2: Switch to Unlimited
        cy.get('[data-testid="itest-throttling-unlimited-radio"]', { timeout: 20000 }).click();

        // Step 3: Save
        cy.get('[data-testid="itest-api-runtime-save-button"]').click();

        // Step 4: Assert success
        cy.get('[data-testid="itest-api-saved-message"]', { timeout: 10000 })
            .should('be.visible');

        // Step 5: TPS fields should no longer be visible
        cy.get('[data-testid="itest-production-tps-input"]').should('not.exist');
        cy.get('[data-testid="itest-sandbox-tps-input"]').should('not.exist');
    });

    after(function () {
        // Cleanup: delete the API
        cy.loginToPublisher(publisher, password);
        cy.visit(`/publisher/apis`);
        cy.get(`[data-testid="itest-api-list-item-${apiName}"]`, { timeout: 30000 })
            .parents('[data-testid="itest-api-list-item"]')
            .find('[data-testid="itest-api-delete-button"]')
            .click();
        cy.get('[data-testid="itest-confirm-api-delete"]').click();

        // Cleanup: delete the user
        cy.carbonLogin(carbonUsername, carbonPassword);
        cy.deleteUser(publisher);
    });
});
