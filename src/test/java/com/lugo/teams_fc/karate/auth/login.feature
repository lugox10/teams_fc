Feature: Login admin para Teams FC (usado por callSingle)

  Scenario: loginAdmin
    * url baseUrl + '/auth/login'
    * header Content-Type = 'application/json'
    * request { username: 'admin', password: 'admin123' }
    When method post
    Then status 200
    And match response contains { token: '#notnull' }
    * def token = response.token
    * print 'admin token obtained ->', token
