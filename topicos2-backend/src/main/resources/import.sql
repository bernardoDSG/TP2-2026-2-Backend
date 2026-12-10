-- Dados iniciais carregados pelo Hibernate em dev e test.
-- Tonalidade usa o ordinal JPA: CLARO=0, ESCURO=1, PURO=2.
-- StatusUso usa StatusUsoConverter: SEMINOVO=1, USADO=2.

create sequence if not exists carro_codigo_veiculo_seq start with 1 increment by 1;

insert into estado (nome, sigla, aliquota_ipva, anos_isencao_ipva, isento_eletrico, taxa_licenciamento) values ('Tocantins', 'TO', 2.00, 15, false, 110.00);
insert into estado (nome, sigla, aliquota_ipva, anos_isencao_ipva, isento_eletrico, taxa_licenciamento) values ('Goias', 'GO', 3.75, 15, false, 240.00);
insert into estado (nome, sigla, aliquota_ipva, anos_isencao_ipva, isento_eletrico, taxa_licenciamento) values ('Distrito Federal', 'DF', 3.50, 15, true, 120.00);
insert into estado (nome, sigla, aliquota_ipva, anos_isencao_ipva, isento_eletrico, taxa_licenciamento) values ('Sao Paulo', 'SP', 4.00, 20, false, 167.74);
insert into estado (nome, sigla, aliquota_ipva, anos_isencao_ipva, isento_eletrico, taxa_licenciamento) values ('Minas Gerais', 'MG', 4.00, 20, false, 150.00);

insert into municipio (nome, estado_id)
values ('Palmas', (select id from estado where sigla = 'TO'));
insert into municipio (nome, estado_id)
values ('Araguaina', (select id from estado where sigla = 'TO'));
insert into municipio (nome, estado_id)
values ('Gurupi', (select id from estado where sigla = 'TO'));
insert into municipio (nome, estado_id)
values ('Goiania', (select id from estado where sigla = 'GO'));

insert into cor (nome, tonalidade) values ('Branco', 2);
insert into cor (nome, tonalidade) values ('Preto', 2);
insert into cor (nome, tonalidade) values ('Prata', 0);
insert into cor (nome, tonalidade) values ('Cinza', 1);
insert into cor (nome, tonalidade) values ('Vermelho', 2);
insert into cor (nome, tonalidade) values ('Azul', 1);

insert into marca (nome) values ('Toyota');
insert into marca (nome) values ('Honda');
insert into marca (nome) values ('Volkswagen');
insert into marca (nome) values ('Chevrolet');
insert into marca (nome) values ('Hyundai');
insert into marca (nome) values ('Fiat');
insert into marca (nome) values ('Jeep');
insert into marca (nome) values ('Ford');
insert into marca (nome) values ('Nissan');
insert into marca (nome) values ('Renault');

insert into categoria (nome) values ('Sedan');
insert into categoria (nome) values ('Hatch');
insert into categoria (nome) values ('SUV');

insert into opcional (nome) values ('Airbag motorista');
insert into opcional (nome) values ('Airbag passageiro');
insert into opcional (nome) values ('Ar-condicionado');
insert into opcional (nome) values ('Direção elétrica');
insert into opcional (nome) values ('Freios ABS');
insert into opcional (nome) values ('Alarme');
insert into opcional (nome) values ('Travas elétricas');
insert into opcional (nome) values ('Turbo');
insert into opcional (nome) values ('Vidros elétricos dianteiros');
insert into opcional (nome) values ('Câmera de ré');
insert into opcional (nome) values ('Central multimídia');
insert into opcional (nome) values ('Controle de estabilidade');
insert into opcional (nome) values ('Sensor de estacionamento');
insert into opcional (nome) values ('Rodas de liga leve');

insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Corolla', 'XEi 2.0 Flex 16V Aut.', 1, 152900.00, 144900.00, 'DISPONIVEL', 'CVT', 'FLEX', 2024, 2025, 18420, 4, 11.80, 'Garantia da Loja (12 meses)', 'Toyota Corolla XEi 2.0 Flex seminovo com revisões em concessionária, excelente estado de conservação e laudo cautelar aprovado.', (select id from cor where nome = 'Prata'), (select id from marca where nome = 'Toyota'), (select id from categoria where nome = 'Sedan'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Civic', 'Touring 1.5 Turbo 16V Aut.', 2, 138900.00, 129900.00, 'DISPONIVEL', 'CVT', 'GASOLINA', 2021, 2021, 54300, 4, 12.10, 'Garantia da Loja (3 meses)', 'Honda Civic Touring 1.5 Turbo com acabamento premium, ótimo desempenho na estrada e baixo consumo.', (select id from cor where nome = 'Preto'), (select id from marca where nome = 'Honda'), (select id from categoria where nome = 'Sedan'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Onix', 'LTZ 1.0 Turbo Flex 12V Aut.', 1, 96900.00, 91900.00, 'DISPONIVEL', 'AUTOMATICO', 'FLEX', 2024, 2025, 22150, 4, 13.40, 'Garantia de Fábrica (até 2027)', 'Chevrolet Onix LTZ 1.0 Turbo automático seminovo, econômico e completo para cidade e viagens.', (select id from cor where nome = 'Vermelho'), (select id from marca where nome = 'Chevrolet'), (select id from categoria where nome = 'Hatch'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'HB20', 'Comfort Plus 1.0 Flex 12V Mec.', 2, null, 74900.00, 'DISPONIVEL', 'MANUAL', 'FLEX', 2022, 2023, 46800, 4, 13.80, 'Garantia da Loja (3 meses)', 'Hyundai HB20 Comfort Plus bem conservado, manutenção em dia e ótimo custo-benefício.', (select id from cor where nome = 'Cinza'), (select id from marca where nome = 'Hyundai'), (select id from categoria where nome = 'Hatch'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Argo', 'Drive 1.3 Firefly Flex 8V CVT', 1, 84900.00, 79900.00, 'DISPONIVEL', 'CVT', 'FLEX', 2024, 2024, 27400, 4, 13.10, 'Garantia da Loja (6 meses)', 'Fiat Argo Drive 1.3 automático CVT seminovo, direção leve e excelente consumo urbano.', (select id from cor where nome = 'Azul'), (select id from marca where nome = 'Fiat'), (select id from categoria where nome = 'Hatch'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Kicks', 'Advance 1.6 16V Flex Xtronic CVT', 1, 124900.00, 117900.00, 'DISPONIVEL', 'CVT', 'FLEX', 2024, 2025, 19600, 4, 11.40, 'Garantia da Loja (12 meses)', 'Nissan Kicks Advance CVT seminovo, SUV confortável, porta-malas espaçoso e câmera de ré.', (select id from cor where nome = 'Prata'), (select id from marca where nome = 'Nissan'), (select id from categoria where nome = 'SUV'));
insert into carro (codigo_veiculo, nome, versao, status_uso, preco_anterior, preco, status_venda, cambio, combustivel, ano_fabricacao, ano_modelo, quilometragem, portas, consumo_medio_kml, garantia, descricao, cor_id, marca_id, categoria_id)
values ('CAR-' || to_char(nextval('carro_codigo_veiculo_seq'), 'FM000000'), 'Kwid', 'Intense 1.0 Flex 12V 4p Mec.', 2, null, 56900.00, 'DISPONIVEL', 'MANUAL', 'FLEX', 2022, 2023, 39200, 4, 15.30, 'Garantia da Loja (3 meses)', 'Renault Kwid Intense extremamente econômico, ideal para uso urbano diário.', (select id from cor where nome = 'Vermelho'), (select id from marca where nome = 'Renault'), (select id from categoria where nome = 'Hatch'));

insert into carro_opcional (carro_id, opcional_id)
select c.id, o.id from carro c join opcional o on o.nome in ('Airbag motorista', 'Airbag passageiro', 'Ar-condicionado', 'Direção elétrica', 'Freios ABS', 'Alarme', 'Travas elétricas', 'Vidros elétricos dianteiros', 'Câmera de ré', 'Central multimídia', 'Controle de estabilidade', 'Sensor de estacionamento', 'Rodas de liga leve') where c.nome in ('Corolla', 'Kicks');
insert into carro_opcional (carro_id, opcional_id)
select c.id, o.id from carro c join opcional o on o.nome in ('Airbag motorista', 'Airbag passageiro', 'Ar-condicionado', 'Direção elétrica', 'Freios ABS', 'Alarme', 'Travas elétricas', 'Turbo', 'Vidros elétricos dianteiros', 'Câmera de ré', 'Central multimídia', 'Controle de estabilidade', 'Rodas de liga leve') where c.nome in ('Civic', 'Onix');
insert into carro_opcional (carro_id, opcional_id)
select c.id, o.id from carro c join opcional o on o.nome in ('Airbag motorista', 'Airbag passageiro', 'Ar-condicionado', 'Direção elétrica', 'Freios ABS', 'Alarme', 'Travas elétricas', 'Vidros elétricos dianteiros', 'Central multimídia') where c.nome in ('HB20', 'Argo', 'Kwid');

insert into setor (nome, linhas, colunas) values ('Setor A', 3, 4);
insert into setor (nome, linhas, colunas) values ('Setor B', 3, 4);
insert into setor (nome, linhas, colunas) values ('Setor C', 2, 4);

insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-01', 1, 1, 'NORMAL', (select id from setor where nome = 'Setor A'), (select id from carro where nome = 'Corolla'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-02', 1, 2, 'COBERTA', (select id from setor where nome = 'Setor A'), (select id from carro where nome = 'Civic'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-03', 1, 3, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-04', 1, 4, 'PREFERENCIAL', (select id from setor where nome = 'Setor A'), (select id from carro where nome = 'Onix'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-05', 2, 1, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-06', 2, 2, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-07', 2, 3, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-08', 2, 4, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-09', 3, 1, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-10', 3, 2, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-11', 3, 3, 'NORMAL', (select id from setor where nome = 'Setor A'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('A-12', 3, 4, 'NORMAL', (select id from setor where nome = 'Setor A'), null);

insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-01', 1, 1, 'NORMAL', (select id from setor where nome = 'Setor B'), (select id from carro where nome = 'HB20'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-02', 1, 2, 'COBERTA', (select id from setor where nome = 'Setor B'), (select id from carro where nome = 'Argo'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-03', 1, 3, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-04', 1, 4, 'PREFERENCIAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-05', 2, 1, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-06', 2, 2, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-07', 2, 3, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-08', 2, 4, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-09', 3, 1, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-10', 3, 2, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-11', 3, 3, 'NORMAL', (select id from setor where nome = 'Setor B'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('B-12', 3, 4, 'NORMAL', (select id from setor where nome = 'Setor B'), (select id from carro where nome = 'Kicks'));

insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-01', 1, 1, 'COBERTA', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-02', 1, 2, 'NORMAL', (select id from setor where nome = 'Setor C'), (select id from carro where nome = 'Kwid'));
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-03', 1, 3, 'NORMAL', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-04', 1, 4, 'PREFERENCIAL', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-05', 2, 1, 'NORMAL', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-06', 2, 2, 'NORMAL', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-07', 2, 3, 'NORMAL', (select id from setor where nome = 'Setor C'), null);
insert into vaga (codigo_vaga, linha, coluna, tipo, setor_id, carro_id)
values ('C-08', 2, 4, 'NORMAL', (select id from setor where nome = 'Setor C'), null);

insert into cliente (nome, cpf, email, telefone)
values ('Ana Paula Ribeiro', '11144477735', 'ana.ribeiro@example.com', '63992345678');
insert into cliente (nome, cpf, email, telefone)
values ('Carlos Eduardo Lima', '93541134780', 'carlos.lima@example.com', '63993456789');
insert into cliente (nome, cpf, email, telefone)
values ('Fernanda Souza Alves', '39053344705', 'fernanda.alves@example.com', '62994567890');

insert into endereco (cep, logradouro, numero, complemento, bairro, municipio_id, cliente_id)
values (
	'77001000', 'Avenida JK', '1200', 'Casa 3', 'Plano Diretor Norte',
	(select id from municipio where nome = 'Palmas' and estado_id = (select id from estado where sigla = 'TO')),
	(select id from cliente where cpf = '11144477735')
);
insert into endereco (cep, logradouro, numero, complemento, bairro, municipio_id, cliente_id)
values (
	'77800000', 'Rua das Palmeiras', '85', null, 'Centro',
	(select id from municipio where nome = 'Araguaina' and estado_id = (select id from estado where sigla = 'TO')),
	(select id from cliente where cpf = '93541134780')
);
insert into endereco (cep, logradouro, numero, complemento, bairro, municipio_id, cliente_id)
values (
	'74000000', 'Rua 10', '450', 'Apartamento 802', 'Setor Oeste',
	(select id from municipio where nome = 'Goiania' and estado_id = (select id from estado where sigla = 'GO')),
	(select id from cliente where cpf = '39053344705')
);