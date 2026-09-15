let usuario = "";

describe("CRUD", () => {
  beforeEach(() => {
    cy.clearLocalStorage();
    usuario = `usuario_teste_${Date.now()}`;

    cy.request({
      method: "POST",
      url: "http://localhost:8080/users",
      body: {
        displayName: "Usuario teste Cypress",
        username: usuario,
        email: `${usuario}@email.com`,
        password: "Senha123@",
      },
    });
  });

  it("cadastra um novo usuario", () => {
    cy.visit("http://localhost:5173/register");

    cy.contains("Criar conta").should("be.visible");

    cy.get('input[name="displayName"]').type("Usuario cadastro Cypress");
    cy.get('input[name="username"]').type(`usuario_cadastro_${Date.now()}`);
    cy.get('input[name="email"]').type(`usuario_cadastro_${Date.now()}@email.com`);
    cy.get('input[name="password"]').type("Senha123@");

    cy.contains("button", "Registrar").click({force: true});

    cy.contains("Usuario cadastrado.").should("be.visible");
  });

  it("faz login com um usuario cadastrado", () => {
    cy.visit("http://localhost:5173/login");

    cy.contains("Entrar").should("be.visible");

    cy.get("#username").type(usuario);
    cy.get("#password").type("Senha123@");
    cy.get("form").contains("button", "Entrar").click();

    cy.contains("h2", "Produtos").should("be.visible");
  });

  it("adiciona um produto no carrinho", () => {
    cy.visit("http://localhost:5173/login");

    cy.get("#username").type(usuario);
    cy.get("#password").type("Senha123@");
    cy.get("form").contains("button", "Entrar").click();

    cy.contains("h2", "Produtos").should("be.visible");
    cy.contains("button", "Adicionar ao carrinho").first().click();
    cy.contains(".p-menuitem-text", "Carrinho").click();

    cy.contains("h1", "Carrinho").should("be.visible");
    cy.contains("button", "Finalizar compra").should("be.visible");
  });

  it("altera e remove um produto do carrinho", () => {
    cy.visit("http://localhost:5173/login");

    cy.get("#username").type(usuario);
    cy.get("#password").type("Senha123@");
    cy.get("form").contains("button", "Entrar").click();

    cy.contains("h2", "Produtos").should("be.visible");
    cy.contains("button", "Adicionar ao carrinho").first().click();
    cy.contains(".p-menuitem-text", "Carrinho").click();

    cy.get(".p-inputnumber-button-up").click();
    cy.get(".cart-quantity-input").should("have.value", "2");

    cy.get(".cart-remove-button").click();
    cy.contains("Seu carrinho esta vazio.").should("be.visible");
  });
});
