const apiUrl = "http://localhost:8080";
const appUrl = "http://localhost:5173";

const user = {
  displayName: "Auanny Teste",
  username: "auanny.teste",
  authorities: [{ authority: "ROLE_USER" }],
};

const newAddress = {
  cep: "123",
  logradouro: "Rua das Flores",
  numero: "45",
  bairro: "Centro",
  complemento: "Casa rosa",
};

const existingAddress = {
  id: 10,
  userId: 1,
  cep: "456",
  logradouro: "Avenida Brasil",
  numero: "100",
  bairro: "Jardim Primavera",
  complemento: "Apartamento 12",
};

const updatedAddress = {
  cep: "789",
  logradouro: "Rua Atualizada",
  numero: "200",
  bairro: "Vila Nova",
  complemento: "Bloco B",
};

const fillAddressForm = (address) => {
  cy.get('input[placeholder="CEP"]').clear().type(address.cep);
  cy.get('input[placeholder="Logradouro"]').clear().type(address.logradouro);
  cy.get('input[placeholder="Numero"]').clear().type(address.numero);
  cy.get('input[placeholder="Bairro"]').clear().type(address.bairro);
  cy.get('input[placeholder="Complemento"]').clear().type(address.complemento);
};

const setupAddressApi = (initialAddresses = []) => {
  let addresses = initialAddresses.map((address) => ({ ...address }));
  let nextId = 100;

  cy.intercept("GET", `${apiUrl}/addresses`, (req) => {
    req.reply(addresses);
  }).as("listAddresses");

  cy.intercept("POST", `${apiUrl}/addresses`, (req) => {
    const savedAddress = {
      ...req.body,
      id: nextId,
      userId: 1,
    };

    nextId += 1;
    addresses.push(savedAddress);
    req.reply({ statusCode: 200, body: savedAddress });
  }).as("createAddress");

  cy.intercept("PUT", `${apiUrl}/addresses/*`, (req) => {
    const id = Number(req.url.split("/").pop());
    const editedAddress = { ...req.body, id, userId: 1 };

    addresses = addresses.map((address) =>
      address.id === id ? editedAddress : address
    );

    req.reply({ statusCode: 200, body: editedAddress });
  }).as("updateAddress");

  cy.intercept("DELETE", `${apiUrl}/addresses/*`, (req) => {
    const id = Number(req.url.split("/").pop());

    addresses = addresses.filter((address) => address.id !== id);
    req.reply({ statusCode: 204 });
  }).as("deleteAddress");
};

const loginAndOpenAccount = () => {
  cy.intercept("POST", `${apiUrl}/login`, {
    statusCode: 200,
    body: {
      token: "token-cypress",
      user,
    },
  }).as("login");

  cy.visit(`${appUrl}/login`);

  cy.get("#username").type(user.username);
  cy.get("#password").type("Senha123");
  cy.contains("button", "Entrar").click();

  cy.wait("@login");

  cy.contains("button", user.displayName).click();
  cy.contains("h1", "Minha conta").should("be.visible");
  cy.wait("@listAddresses");
};

describe("CRUD de enderecos em Minha conta", () => {
  beforeEach(() => {
    cy.clearLocalStorage();
  });

  it("cadastra um novo endereco", () => {
    setupAddressApi();
    loginAndOpenAccount();

    cy.contains("Nenhum endereco cadastrado.").should("be.visible");

    fillAddressForm(newAddress);
    cy.contains("button", "Salvar endereco").click();

    cy.wait("@createAddress")
      .its("request.body")
      .should("include", newAddress);

    cy.wait("@listAddresses");

    cy.contains(".address-item", newAddress.logradouro).within(() => {
      cy.contains(newAddress.numero).should("be.visible");
      cy.contains(newAddress.bairro).should("be.visible");
      cy.contains(newAddress.complemento).should("be.visible");
    });
  });

  it("lista enderecos ja cadastrados", () => {
    setupAddressApi([existingAddress]);
    loginAndOpenAccount();

    cy.contains(".address-item", existingAddress.logradouro).within(() => {
      cy.contains(existingAddress.numero).should("be.visible");
      cy.contains(existingAddress.bairro).should("be.visible");
      cy.contains(existingAddress.cep).should("be.visible");
      cy.contains(existingAddress.complemento).should("be.visible");
    });
  });

  it("edita um endereco cadastrado", () => {
    setupAddressApi([existingAddress]);
    loginAndOpenAccount();

    cy.contains(".address-item", existingAddress.logradouro)
      .contains("button", "Editar")
      .click();

    cy.contains(".p-card-title", "Editar endereco").should("be.visible");

    fillAddressForm(updatedAddress);
    cy.contains("button", "Atualizar endereco").click();

    cy.wait("@updateAddress")
      .its("request.body")
      .should("include", updatedAddress);

    cy.wait("@listAddresses");

    cy.contains(".address-item", updatedAddress.logradouro).within(() => {
      cy.contains(updatedAddress.numero).should("be.visible");
      cy.contains(updatedAddress.bairro).should("be.visible");
      cy.contains(updatedAddress.complemento).should("be.visible");
    });

    cy.contains(".address-item", existingAddress.logradouro).should("not.exist");
  });

  it("exclui um endereco cadastrado", () => {
    setupAddressApi([existingAddress]);
    loginAndOpenAccount();

    cy.contains(".address-item", existingAddress.logradouro)
      .contains("button", "Excluir")
      .click();

    cy.get(".p-confirm-dialog")
      .contains("button", "Excluir")
      .click();

    cy.wait("@deleteAddress");

    cy.contains(".address-item", existingAddress.logradouro).should("not.exist");
    cy.contains("Nenhum endereco cadastrado.").should("be.visible");
  });
});